# X-Earshot

Control Bose QuietComfort Ultra Headphones (2nd Gen) from a small macOS app or the terminal. Switch between Quiet and Aware, set noise cancellation from 0 to 10, and adjust the headphone’s three-band equalizer. Each write is checked against the headphone’s response.

## Build and use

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

## Android and multipoint

For Android, the separate upstream [Earshot app](https://github.com/HellzYeahh/earshot) connects directly to the headphones over Bluetooth. Open its Home page for listening modes and noise control and Sound → Headphone EQ for the three onboard bands. The Android app runs independently of X-Earshot.

With multipoint enabled, connect both hosts, pause audio on the first host, and play audio on the second. macOS and Android playback handoff was checked in both directions on the QC Ultra Headphones (2nd Gen).

## Icons

Pick an original vector design at build time, for example `./build.sh pixel`.

| Default | Outline | Bold | Pixel | Dot Grid | Retro | Material |
| --- | --- | --- | --- | --- | --- | --- |
| ![Default](icons/default.svg) | ![Outline](icons/outline.svg) | ![Bold](icons/bold.svg) | ![Pixel](icons/pixel.svg) | ![Dot Grid](icons/dot-grid.svg) | ![Retro](icons/retro.svg) | ![Material](icons/material.svg) |

## License

X-Earshot code and original artwork are GPL-3.0-only. [bosectl/pybmap](https://github.com/aaronsb/bosectl) and [PyObjC](https://github.com/ronaldoussoren/pyobjc) are MIT-licensed dependencies. The build includes their package metadata and the pybmap notice. Bose and the Android Earshot project are independent of X-Earshot.
