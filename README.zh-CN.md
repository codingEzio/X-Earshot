# X-Earshot

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

在系统蓝牙中配对后，X-Earshot 按当前耳机的能力显示模式、降噪强度和耳机均衡器。QC35／QC35 II 提供高、低、关三档降噪。Ultra 二代另有通透和三段 EQ。音量控制当前设备的音频输出。macOS 提供窗口和 CLI，Android 版可独立使用。

## macOS

Apple 芯片版解压后，把 **X-Earshot.app** 拖到「应用程序」。包内含 Python 和蓝牙库。应用为临时签名，尚无 Apple 公证。通过浏览器下载后，macOS 可能要求在「隐私与安全性」中允许打开。

用 Xcode 命令行工具和 Homebrew 的 `uv`、`librsvg` 运行 `./package-macos.sh`，安装包会生成在 `build/`。界面支持英语、简体中文、繁体中文、日语、韩语，跟随 App 或系统语言。

## Android

基于 [Earshot 0.9.1](https://github.com/HellzYeahh/earshot/releases/tag/v0.9.1)。X-Earshot 预览版使用独立包名，可与原版并装。对耳机发控制命令时，请只打开其中一个。连接、聆听模式、降噪和耳机 EQ 等常用界面支持简中和繁中，其他页面及耳机发回的预设名称可能显示英文。

安卓版打开即是单屏控制面板。支持耳机均衡器时，可在面板内打开调节。

配置 JDK 17+、Python 3 和 Android SDK 37 后，运行 `./package-android.sh` 在 `build/` 生成调试签名 APK。详细依赖、CLI 和构建参数见[英文指南](README.md)。源码和原创图标按 [GPL-3.0-only](LICENSE) 发布，[Android 上游](android/LICENSE-Earshot.txt)保留 MIT 许可。
