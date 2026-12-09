import AppKit
import SwiftUI

struct ControlsView: View {
    let state: HeadphoneState?
    let busy: Bool
    let error: String?
    let volumeError: String?
    let volumeBusy: Bool
    let volume: Int?
    @Binding var noise: Int
    @Binding var eq: [Int]
    let refresh: () -> Void
    let setMode: (String) -> Void
    let setNoise: (Int) -> Void
    let setVolume: (Int) -> Void
    let setEQ: ([Int]) -> Void

    @State private var showEQ = false
    @State private var outputDraft: Int?

    var body: some View {
        VStack(alignment: .leading, spacing: 18) {
            header
            if let state = state {
                listening(state).disabled(busy)
            }
            if let volume = volume {
                Divider()
                slider("Output volume", value: Binding(
                    get: { outputDraft ?? volume },
                    set: { outputDraft = $0 }
                ), range: 0...100) {
                    guard let value = outputDraft else { return }
                    outputDraft = nil
                    setVolume(value)
                }
                .disabled(volumeBusy)
            }
            if let state = state, state.eq != nil {
                DisclosureGroup("Equalizer", isExpanded: $showEQ) {
                    VStack(spacing: 8) {
                        ForEach(Array(["Bass", "Mid", "Treble"].enumerated()), id: \.offset) { index, label in
                            slider(label, value: $eq[index], range: -10...10)
                        }
                        Button("Apply EQ") { setEQ(eq) }
                            .disabled(eq == state.eq)
                            .frame(maxWidth: .infinity, alignment: .trailing)
                    }
                    .padding(.top, 8)
                }
                .disabled(busy)
            }
            if let error = error {
                Text(error).font(.callout).foregroundStyle(.secondary)
                if state == nil {
                    Button("Bluetooth Settings") {
                        if let url = URL(string: "x-apple.systempreferences:com.apple.BluetoothSettings") {
                            NSWorkspace.shared.open(url)
                        }
                    }
                }
            }
            if let error = volumeError {
                Text(error).font(.callout).foregroundStyle(.secondary)
            }
        }
        .padding(22)
        .frame(width: 376, alignment: .leading)
    }

    private var header: some View {
        HStack(spacing: 10) {
            Image(systemName: "headphones")
                .font(.title2)
                .accessibilityHidden(true)
            if let name = state?.name {
                Text(name).font(.headline).fixedSize(horizontal: false, vertical: true)
            } else {
                Text(busy ? "Connecting…" : "Headphones").font(.headline)
            }
            Spacer()
            if busy {
                ProgressView().controlSize(.small).accessibilityLabel("Working")
            } else {
                Button(action: refresh) { Image(systemName: "arrow.clockwise") }
                    .help("Refresh headphones")
                    .accessibilityLabel("Refresh headphones")
            }
        }
    }

    @ViewBuilder
    private func listening(_ state: HeadphoneState) -> some View {
        if !state.modes.isEmpty {
            Picker("Listening mode", selection: Binding(
                get: { state.selectedMode ?? "" },
                set: { value in
                    guard state.modes.contains(value) else { return }
                    setMode(value)
                }
            )) {
                if state.selectedMode.map(state.modes.contains) != true { Text("Other").tag(state.selectedMode ?? "") }
                ForEach(state.modes, id: \.self) { mode in
                    Text(localized(["quiet": "Quiet", "aware": "Aware", "high": "High", "low": "Low", "off": "Off"][mode] ?? mode))
                        .tag(mode)
                }
            }
            .pickerStyle(.segmented)
            .labelsHidden()
        }
        if state.noiseActive, let current = state.noise {
            slider("Noise cancellation", value: $noise, range: 0...10) {
                if noise != current { setNoise(noise) }
            }
        }
    }

    private func slider(_ label: String, value: Binding<Int>, range: ClosedRange<Int>,
                        onCommit: @escaping () -> Void = {}) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Text(localized(label))
                Spacer()
                Text(value.wrappedValue.formatted()).monospacedDigit().foregroundStyle(.secondary)
            }
            .accessibilityHidden(true)
            Slider(value: Binding(get: { Double(value.wrappedValue) },
                                  set: { value.wrappedValue = Int($0.rounded()) }),
                   in: Double(range.lowerBound)...Double(range.upperBound), step: 1) {
                Text(localized(label))
            } onEditingChanged: { editing in
                if !editing { onCommit() }
            }
            .labelsHidden()
        }
    }
}

@main
struct BoseControlsApp: App {
    @StateObject private var controls = Controls()

    var body: some Scene {
        Window("X-Earshot", id: "controls") {
            ControlsView(
                state: controls.state, busy: controls.busy, error: controls.error,
                volumeError: controls.volumeError, volumeBusy: controls.volumeBusy, volume: controls.volume,
                noise: $controls.noise, eq: $controls.eq, refresh: controls.refresh,
                setMode: controls.selectMode,
                setNoise: { controls.run(["noise", String($0)]) },
                setVolume: { controls.output($0) },
                setEQ: { controls.run(["eq"] + $0.map(String.init)) }
            )
            .task { controls.refresh() }
            .onReceive(NotificationCenter.default.publisher(for: NSApplication.didBecomeActiveNotification)) { _ in
                controls.refresh()
            }
        }
        .windowResizability(.contentSize)
    }
}
