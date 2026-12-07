# X-Earshot

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

Control Bose QuietComfort Ultra Headphones (2nd Gen) from a small macOS app or the terminal. Switch between Quiet and Aware, set noise cancellation from 0 to 10, and adjust the headphone’s three-band equalizer. Each write is checked against the headphone’s response.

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

Pair the headphones in System Settings → Bluetooth and allow Bluetooth when macOS prompts. The app targets macOS 14 or later. Its headset support has been exercised on Apple silicon and the QC Ultra Headphones (2nd Gen). Other headphone models are outside the current device selector.

The app finds Homebrew Python 3.14 on Apple silicon and Intel. An alternate interpreter can be selected for both the build and the CLI with the absolute executable path in `X_EARSHOT_PYTHON`. A GUI launched from Finder uses its inherited environment.

```sh
control=build/X-Earshot.app/Contents/Resources/x-earshot
"$control" status
"$control" aware
"$control" quiet
"$control" noise 7
"$control" eq 4 2 2
```

A listening mode or EQ change takes effect on the headphones. A second device can read that state after connecting and refreshing.

## Android

X-Earshot for Android is based on [Earshot 0.9.1](https://github.com/HellzYeahh/earshot/releases/tag/v0.9.1). The preview APK uses its own package ID and can coexist with upstream Earshot. Use a single controller at a time for the headset's control connection. Android works independently of the Mac app.

Open **Logs** for timestamped Bluetooth events. Media codec changes, call audio, and connection errors use distinct colors. Pause and resume the current recording, or stop and restart while retaining earlier logs.

Choose Simplified Chinese, Traditional Chinese, English, or the system language on the setup screen or under **More → App preferences → Language**. Simplified Chinese is the initial default. The two Chinese translations cover setup, preferences, and core controls. Some advanced screens and headset-supplied names still use English. On Android 13 and later, the selection also appears in Android's per-app language settings.

Aurora is the default when no appearance is saved. Choose Aurora, Field, or system colors in **App preferences → Appearance**. See the [Android theme guide](android/THEMING.md) for the editable Compose files.

Build the preview with JDK 17+, Python 3, Android SDK 37 and `ANDROID_HOME` configured:

```sh
./package-android.sh
adb install build/X-Earshot-1.3.0-Android-preview.apk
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
