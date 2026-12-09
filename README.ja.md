# X-Earshot

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

システムのBluetoothでペアリングすると、対応するモード、ノイズキャンセリング、ヘッドホンのEQが表示されます。QC35／QC35 IIでは高・低・オフを切り替えられます。Ultra第2世代は外音取り込みと3バンドEQにも対応します。音量は端末の出力を調整します。macOSにはウインドウとCLIがあり、Android版は単独で動作します。

## macOS

Appleシリコン向けのZIPを展開し、**X-Earshot.app** を「アプリケーション」に移動してください。PythonとBluetoothライブラリが同梱されています。アプリはアドホック署名済みで、Appleの公証はありません。ダウンロードしたアプリを開くには「プライバシーとセキュリティ」で許可が必要な場合があります。

Xcode Command Line ToolsとHomebrewの `uv`、`librsvg` を導入してから `./package-macos.sh` を実行すると、`build/` にZIPが生成されます。画面はアプリまたはシステムの言語設定に従い、日本語、英語、簡体字中国語、繁体字中国語、韓国語で表示できます。

## Android

[Earshot 0.9.1](https://github.com/HellzYeahh/earshot/releases/tag/v0.9.1) がベースです。プレビューAPKは別のアプリIDで、元のEarshotと併用できます。ヘッドホンの操作には一度に一方のアプリを使ってください。接続、モード、ノイズキャンセリング、EQの主な画面は英語と簡体字・繁体字中国語に対応しています。

Android版は1画面で操作します。ヘッドホンのEQに対応する場合は、同じ画面からダイアログを開けます。

JDK 17以降、Python 3、Android SDK 37を準備し、`./package-android.sh` を実行すると `build/` にデバッグ署名のAPKが生成されます。CLIなどの詳細は[英語版ガイド](README.md)を参照してください。本プロジェクトは [GPL-3.0-only](LICENSE)、[Androidの上流プロジェクト](android/LICENSE-Earshot.txt)はMITライセンスです。
