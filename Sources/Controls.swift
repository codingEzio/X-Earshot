import AppKit
import SwiftUI

func localized(_ key: String) -> String {
    Bundle.main.localizedString(forKey: key, value: key, table: nil)
}

struct HeadphoneState: Decodable {
    let name: String
    let selectedMode: String?
    let modes: [String]
    let noise: Int?
    let noiseActive: Bool
    let eq: [Int]?
}

private enum ControlError: LocalizedError {
    case command(String)

    var errorDescription: String? {
        switch self {
        case .command(let message): localized(message)
        }
    }
}

private func control<T: Decodable>(_ arguments: [String], as type: T.Type) throws -> T {
    guard let helper = Bundle.main.url(forResource: "x-earshot", withExtension: nil) else {
        throw ControlError.command("The X-Earshot helper could not be found.")
    }
    let job = Process()
    let output = Pipe()
    let errors = Pipe()
    job.executableURL = helper
    job.arguments = arguments
    job.standardOutput = output
    job.standardError = errors
    try job.run()
    let timeout = DispatchWorkItem {
        if job.isRunning { job.terminate() }
    }
    DispatchQueue.global().asyncAfter(deadline: .now() + .seconds(24), execute: timeout)
    job.waitUntilExit()
    timeout.cancel()
    guard job.terminationStatus == 0 else {
        let data = errors.fileHandleForReading.readDataToEndOfFile()
        let message = String(decoding: data, as: UTF8.self).trimmingCharacters(in: .whitespacesAndNewlines)
        throw ControlError.command(message.isEmpty
            ? "The headphones did not respond. Check Bluetooth and refresh."
            : message)
    }
    return try JSONDecoder().decode(type, from: output.fileHandleForReading.readDataToEndOfFile())
}

@MainActor
final class Controls: ObservableObject {
    @Published private(set) var state: HeadphoneState?
    @Published private(set) var busy = false
    @Published private(set) var error: String?
    @Published private(set) var volumeError: String?
    @Published private(set) var volumeBusy = false
    @Published var volume: Int?
    @Published var noise = 0
    @Published var eq = [0, 0, 0]

    private struct Output: Decodable { let volume: Int }

    func refresh() {
        run(["status"])
        output()
    }

    func selectMode(_ mode: String) {
        run(mode == "quiet" || mode == "aware" ? [mode] : ["anr", mode])
    }

    func run(_ arguments: [String]) {
        guard !busy else { return }
        busy = true
        error = nil
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            let result = Result { try control(arguments, as: HeadphoneState.self) }
            DispatchQueue.main.async {
                guard let self else { return }
                switch result {
                case .success(let updated):
                    self.state = updated
                    self.noise = updated.noise ?? 0
                    self.eq = updated.eq ?? [0, 0, 0]
                case .failure(let failure):
                    self.noise = self.state?.noise ?? 0
                    self.eq = self.state?.eq ?? [0, 0, 0]
                    if arguments == ["status"] { self.state = nil }
                    self.error = failure.localizedDescription
                }
                self.busy = false
            }
        }
    }

    func output(_ level: Int? = nil) {
        guard !volumeBusy else { return }
        volumeBusy = true
        volumeError = nil
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            let arguments = ["volume"] + (level.map { [String($0)] } ?? [])
            let result = Result { try control(arguments, as: Output.self) }
            DispatchQueue.main.async {
                guard let self else { return }
                switch result {
                case .success(let reading): self.volume = reading.volume
                case .failure:
                    self.volume = nil
                    if level != nil { self.volumeError = localized("Could not set output volume. Refresh to retry.") }
                }
                self.volumeBusy = false
            }
        }
    }
}
