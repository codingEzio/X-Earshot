# X-Earshot

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md) · [한국어](README.ko.md)

透過藍牙調整 Bose QuietComfort Ultra 第二代頭戴式耳機的降噪、通透與耳機內建三段 EQ。macOS 提供簡潔視窗與 CLI，Android 版可獨立使用。

## macOS

將 Apple 晶片版解壓縮後，把 **X-Earshot.app** 拖到「應用程式」。安裝包包含 Python 和藍牙函式庫。App 採臨時簽署，尚無 Apple 公證。由瀏覽器下載後，macOS 可能要求在「隱私權與安全性」中允許開啟。

安裝 Xcode 命令列工具和 Homebrew 的 `uv`、`librsvg` 後，執行 `./package-macos.sh`。安裝檔會產生在 `build/`。介面支援英語、簡體中文、繁體中文、日語及韓語，跟隨 App 或系統語言。

## Android

以 [Earshot 0.9.1](https://github.com/HellzYeahh/earshot/releases/tag/v0.9.1) 為基礎。X-Earshot 預覽版使用獨立套件 ID，可與原版並存。請一次使用一個 App 控制耳機。連線、聆聽模式、降噪與耳機 EQ 等常用介面支援繁中和簡中，其餘頁面與耳機回傳的預設名稱可能仍顯示英文。

在 **記錄** 頁檢視帶時間的藍牙事件。媒體編碼、通話音訊和連線故障用不同顏色顯示。可暫停、繼續、停止和重新開始，舊記錄會保留。

設定 JDK 17+、Python 3 和 Android SDK 37 後，執行 `./package-android.sh` 在 `build/` 產生偵錯簽署的 APK。詳細依賴、CLI 和建置參數見[英文指南](README.md)。原始碼與原創圖示採 [GPL-3.0-only](LICENSE)，[Android 上游](android/LICENSE-Earshot.txt)保留 MIT 授權。
