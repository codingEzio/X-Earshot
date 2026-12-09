# X-Earshot

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

시스템 Bluetooth에서 페어링하면 연결된 헤드폰이 지원하는 모드, 노이즈 캔슬링, 헤드폰 EQ가 표시됩니다. QC35와 QC35 II는 높음, 낮음, 끄기를 지원합니다. Ultra 2세대는 주변음 모드와 3밴드 EQ도 지원합니다. 음량은 기기의 현재 출력을 조절합니다. macOS에는 창과 CLI가 있으며 Android 앱은 단독으로 동작합니다.

## macOS

Apple Silicon용 ZIP을 풀고 **X-Earshot.app**을 응용 프로그램 폴더로 옮깁니다. Python과 Bluetooth 라이브러리가 포함되어 있습니다. 이 앱은 임시 서명되어 있으며 Apple 공증을 받지 않았습니다. 다운로드한 앱을 처음 열 때 개인정보 보호 및 보안에서 허용해야 할 수 있습니다.

Xcode Command Line Tools와 Homebrew의 `uv`, `librsvg`를 설치한 뒤 `./package-macos.sh`를 실행하면 `build/`에 ZIP이 생성됩니다. 화면은 앱 또는 시스템 언어 설정에 따라 한국어, 영어, 중국어 간체·번체, 일본어를 지원합니다.

## Android

[Earshot 0.9.1](https://github.com/HellzYeahh/earshot/releases/tag/v0.9.1)을 기반으로 합니다. 미리보기 APK는 별도의 앱 ID를 사용하므로 기존 Earshot과 함께 설치할 수 있습니다. 헤드폰 제어는 한 번에 한 앱에서 사용하세요. 연결, 모드, 노이즈 캔슬링, EQ의 주요 화면은 영어와 중국어 간체·번체를 지원합니다.

Android 앱은 한 화면에서 조작합니다. 헤드폰이 EQ를 지원하면 같은 화면에서 대화상자를 열 수 있습니다.

JDK 17 이상, Python 3, Android SDK 37을 준비한 뒤 `./package-android.sh`를 실행하면 `build/`에 디버그 서명된 APK가 생성됩니다. CLI와 빌드 옵션은 [영어 가이드](README.md)에 있습니다. 이 프로젝트는 [GPL-3.0-only](LICENSE)이며 [Android 원본 프로젝트](android/LICENSE-Earshot.txt)의 MIT 라이선스를 유지합니다.
