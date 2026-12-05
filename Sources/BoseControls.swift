import AppKit
import SwiftUI

private func localized(_ key: String) -> String {
    Bundle.main.localizedString(forKey: key, value: key, table: nil)
}

struct HeadphoneState: Decodable {
    let mode: String
    let modeIndex: Int
    let noise: Int
    let noiseActive: Bool
    let eq: [Int]
}

private enum ControlError: LocalizedError {
    case command(String)

    var errorDescription: String? {
        switch self {
        case .command(let message): localized(message)
        }
    }
}

private func control(_ arguments: [String]) throws -> HeadphoneState {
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
    return try JSONDecoder().decode(HeadphoneState.self, from: output.fileHandleForReading.readDataToEndOfFile())
}

@MainActor
final class Controls: ObservableObject {
    @Published private(set) var state: HeadphoneState?
    @Published private(set) var busy = false
    @Published private(set) var error: String?
    @Published var noise = 0
    @Published var eq = [0, 0, 0]

    func run(_ arguments: [String]) {
        guard !busy else { return }
        let operation = arguments.first
        let keepNoise = state.map { $0.noise != noise } == true
            && operation != "noise" && operation != "quiet" && operation != "aware"
        let keepEQ = state.map { $0.eq != eq } == true && operation != "eq"
        busy = true
        error = nil
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            let result = Result { try control(arguments) }
            DispatchQueue.main.async {
                guard let self else { return }
                switch result {
                case .success(let updated):
                    self.state = updated
                    if !keepNoise { self.noise = updated.noise }
                    if !keepEQ { self.eq = updated.eq }
                case .failure(let failure):
                    self.error = failure.localizedDescription
                }
                self.busy = false
            }
        }
    }
}

struct ControlsView: View {
    @StateObject var model = Controls()
    private let bandNames = ["Bass", "Mid", "Treble"].map(localized)

    var body: some View {
        VStack(alignment: .leading, spacing: 15) {
            header
            if let state = model.state {
                soundControls(state)
                    .disabled(model.busy || model.error != nil)
            }
            if let error = model.error {
                Label(error, systemImage: "exclamationmark.circle")
                    .font(.callout)
                    .fixedSize(horizontal: false, vertical: true)
                Button("Bluetooth Settings") {
                    if let url = URL(string: "x-apple.systempreferences:com.apple.BluetoothSettings") {
                        NSWorkspace.shared.open(url)
                    }
                }
            }
        }
        .padding(20)
        .frame(width: 378, alignment: .leading)
        .onAppear { if model.state == nil && model.error == nil { model.run(["status"]) } }
    }

    private var header: some View {
        HStack(spacing: 10) {
            Image(systemName: "headphones")
                .font(.system(size: 21, weight: .medium))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text("Bose QC Ultra 2")
                    .font(.headline)
                Text(connectionStatus)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .accessibilityIdentifier("headphone.status")
            }
            Spacer()
            if model.busy {
                ProgressView().controlSize(.small).accessibilityLabel("Working")
            }
            Button {
                model.run(["status"])
            } label: {
                Image(systemName: "arrow.clockwise")
            }
            .help("Refresh headphones")
            .accessibilityLabel("Refresh headphones")
            .disabled(model.busy)
        }
    }

    private var connectionStatus: String {
        if model.busy { return localized(model.state == nil ? "Connecting…" : "Updating…") }
        if model.error != nil { return localized("Refresh to read current settings") }
        if let state = model.state { let preset = state.modeIndex < 4 || state.modeIndex == 255
            return preset ? localized(state.modeIndex < 2 ? "Connected" : state.mode) : state.mode }
        return localized("Connecting…")
    }

    private func soundControls(_ state: HeadphoneState) -> some View {
        VStack(alignment: .leading, spacing: 13) {
            HStack(spacing: 8) {
                modeButton("Quiet", command: "quiet", selected: state.modeIndex == 0)
                modeButton("Aware", command: "aware", selected: state.modeIndex == 1)
            }
            .controlSize(.large)

            Divider()

            VStack(alignment: .leading, spacing: 6) {
                HStack {
                    Text("Noise cancellation").font(.subheadline.weight(.semibold))
                    Spacer()
                    Button("Apply Level") { model.run(["noise", String(model.noise)]) }
                        .disabled(!state.noiseActive || model.noise == state.noise)
                }
                level(localized("Level"), value: $model.noise, range: 0...10, signed: false)
                    .disabled(!state.noiseActive)
                Text(localized(state.noiseActive ? "0 More ambient · 10 Maximum ANC" : "Select Quiet to adjust the level."))
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .padding(.leading, 56)
            }

            Divider()

            VStack(alignment: .leading, spacing: 6) {
                HStack {
                    Text("Equalizer").font(.subheadline.weight(.semibold))
                    Spacer()
                    Button("Flat") { model.eq = [0, 0, 0] }
                        .disabled(model.eq == [0, 0, 0])
                        .help("Set all bands to zero")
                    Button("Apply EQ") { model.run(["eq"] + model.eq.map(String.init)) }
                        .disabled(model.eq == state.eq)
                }
                ForEach(bandNames.indices, id: \.self) { index in
                    level(bandNames[index], value: $model.eq[index], range: -10...10, signed: true)
                }
            }
        }
    }

    private func modeButton(_ title: String, command: String, selected: Bool) -> some View {
        Button {
            if !selected { model.run([command]) }
        } label: {
            Label(localized(title), systemImage: selected ? "checkmark.circle.fill" : "circle")
                .frame(maxWidth: .infinity)
                .padding(.vertical, 2)
        }
        .accessibilityAddTraits(selected ? .isSelected : [])
        .help(localized(command == "aware" ? "Hear your surroundings" : "Use maximum noise cancellation"))
    }

    private func level(_ label: String, value: Binding<Int>, range: ClosedRange<Double>, signed: Bool) -> some View {
        HStack(spacing: 8) {
            Text(label).frame(width: 48, alignment: .leading)
                .accessibilityHidden(true)
            Slider(value: Binding(get: { Double(value.wrappedValue) },
                                  set: { value.wrappedValue = Int($0.rounded()) }),
                   in: range, step: 1) { Text(label) }
                .labelsHidden()
                .accessibilityLabel(label)
            Text(signed ? String(format: "%+d", value.wrappedValue) : String(value.wrappedValue))
                .monospacedDigit()
                .frame(width: 27, alignment: .trailing)
                .accessibilityHidden(true)
        }
    }
}

@main
struct BoseControlsApp: App {
    var body: some Scene {
        Window("X-Earshot", id: "controls") {
            ControlsView()
        }
        .windowResizability(.contentSize)
    }
}
