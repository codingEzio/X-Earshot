# X-Earshot

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

Control headphones from a compact macOS and Android home screen. The connected headset determines which modes, noise levels and three-band EQ appear. Volume controls the host's current audio output.

- Bose QC35 and QC35 II expose High, Low and Off. Off disables noise cancellation. These models do not expose microphone passthrough or headphone EQ.
- Bose QC Ultra Headphones (2nd Gen) expose Quiet, Aware, adjustable noise cancellation and headphone EQ.
- Other models use compatible drivers and reported capabilities. macOS uses the bundled Bose catalog, and Android uses the upstream headset drivers. Pair through system Bluetooth. Capability detection and control work locally.

## macOS

Unzip the Apple silicon package and drag **X-Earshot.app** into Applications. The package includes Python and the Bluetooth libraries. This build is ad-hoc signed and has no Apple notarization. macOS may require approval in Privacy & Security for a downloaded copy.

To build the package from source on an Apple silicon Mac:

```sh
xcode-select --install
brew install uv librsvg
./package-macos.sh
```

The app and ZIP appear in `build/`. The package build downloads and verifies the pinned [Python 3.14.10 standalone runtime](https://github.com/astral-sh/python-build-standalone/releases/tag/20261110). The Mac interface follows the app or system language in English, Simplified Chinese, Traditional Chinese, Japanese, or Korean.

### Build without a bundled runtime

Install the Xcode Command Line Tools plus Python 3.14, uv, and librsvg. The build fetches pinned Bluetooth dependencies. Usage after the build is local over Bluetooth.

```sh
brew install python@3.14 uv librsvg
./build.sh
open build/X-Earshot.app
```

Pair the headphones in System Settings → Bluetooth and allow Bluetooth when macOS prompts. The app targets macOS 14 or later. The app selects a single connected Bose headset with a driver in its bundled catalog. If several supported headsets are connected, disconnect the others in Bluetooth settings before refreshing.

The app finds Homebrew Python 3.14 on Apple silicon and Intel. An alternate interpreter can be selected for both the build and the CLI with the absolute executable path in `X_EARSHOT_PYTHON`. A GUI launched from Finder uses its inherited environment.

```sh
control=build/X-Earshot.app/Contents/Resources/x-earshot
"$control" status
"$control" anr low   # QC35 and QC35 II
"$control" volume    # Read the current Mac output volume
"$control" aware
"$control" quiet
"$control" noise 7
"$control" eq 4 2 2
```

A listening mode or EQ change takes effect on the headphones. A second device can read that state after connecting and refreshing.

## Android

X-Earshot for Android is based on [Earshot 0.9.1](https://github.com/HellzYeahh/earshot/releases/tag/v0.9.1). The preview APK uses its own package ID and can coexist with upstream Earshot. Use a single controller at a time for the headset's control connection. Android works independently of the Mac app.

The Android app opens a single fixed control panel. Tap the headset name to switch paired devices. Earshot limits media-volume changes to 50% by default. Raising the limit above 50% requires two confirmations in the volume settings. EQ opens in a dialog when supported. Android’s per-app language settings are available on Android 13 or later.

Build the preview with JDK 17+, Python 3, Android SDK 37 and `ANDROID_HOME` configured:

```sh
./package-android.sh
adb install build/X-Earshot-1.4.3-Android-preview.apk
```

The script verifies the upstream source archive and builds a Gradle debug-signed preview. You can also [download the original upstream APK](https://github.com/HellzYeahh/earshot/releases/tag/v0.9.1).

## Multipoint

With multipoint enabled, connect both hosts, pause audio on the first host, and play audio on the second. macOS and Android playback handoff was checked in both directions on the QC Ultra Headphones (2nd Gen).

## Icons

Pick an original vector design at build time, for example `./build.sh pixel`.

| Default | Outline | Bold | Pixel | Dot Grid | Retro | Material |
| --- | --- | --- | --- | --- | --- | --- |
| ![Default](icons/default.svg) | ![Outline](icons/outline.svg) | ![Bold](icons/bold.svg) | ![Pixel](icons/pixel.svg) | ![Dot Grid](icons/dot-grid.svg) | ![Retro](icons/retro.svg) | ![Material](icons/material.svg) |

## License

X-Earshot code and original artwork are GPL-3.0-only. [bosectl/pybmap](https://github.com/aaronsb/bosectl) and [PyObjC](https://github.com/ronaldoussoren/pyobjc) are MIT-licensed dependencies. The build includes their package metadata and the pybmap notice. The Android overlay preserves the [upstream Earshot MIT notice](android/LICENSE-Earshot.txt). Bose and upstream Earshot are independent of X-Earshot.
