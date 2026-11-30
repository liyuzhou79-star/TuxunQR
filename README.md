# TuxunQR

免費開源的 QR 碼與條碼掃描器（Android）。

全部識別都在本機完成：不聯網、無廣告、無追蹤、不收集任何數據。App 本身甚至不申請網絡權限。

## 功能

- **識別QR**：相機實時掃描 QR 碼與常見條碼（EAN、UPC、Code 128 等），也能從相冊導入圖片識別
- **掃完能幹事**：網址一鍵打開、WiFi 一鍵連接、名片一鍵存聯繫人、文字一鍵複製與分享
- **製作QR**：文字、網址、WiFi、名片四種 QR 碼，生成後可保存到相冊或分享
- **歷史記錄**：掃過和做過的自動保存，可搜索、可刪除，點開就能再用
- **四種主題**：黑白、紫、粉、藍，第一次打開就能選，之後在設置裡隨時換
- **細節**：掃描成功震動與提示音（可關）、預測性返回手勢、相機權限完整引導流程

## 下載

到本倉庫的 Releases 頁下載最新版 APK 安裝。arm64-v8a 適用於絕大多數手機，老設備可選 armeabi-v7a。

## 構建

```bash
./gradlew :app:testDebugUnitTest   # 單元測試
./gradlew :app:assembleRelease     # 正式包
```

技術棧：Kotlin + Jetpack Compose（Material 3）、CameraX、ZXing core。

簽名說明：當前版本用倉庫內置的固定測試鑰簽名（`tools/test-signing.keystore`），目的是保證各版本之間可以覆蓋升級；它不是正式發行鑰，正式鑰啟用後會在發布說明中說明。

## 許可

GPLv3。掃碼與生成使用 [ZXing](https://github.com/zxing/zxing)（Apache 2.0），相機使用 CameraX。
