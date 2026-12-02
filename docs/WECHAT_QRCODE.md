# 微信 QRCode 兜底引擎：來源與構建（v1.0.167）

v1.0.167 起，TuxunQR 的解碼鏈在 zxing-cpp 與 Java ZXing 之後
多了一重兜底：OpenCV contrib 的 wechat_qrcode 模塊（微信
計算機視覺團隊貢獻給 OpenCV 的 QR 檢測/解碼器）。它只讀
QR 碼，只在前兩個引擎都認不出時才被調用，命中照常過跨幀
一致確認。這份文件記錄它的來源、釘死版本與構建方法——所
有二進制都由本項目自己的 CI 從下列源碼編出，倉庫不提交
任何來歷不明的預編譯文件。

## 釘死來源

| 件 | 來源 | 釘死點 | SHA-256 |
| --- | --- | --- | --- |
| OpenCV 本體 | github.com/opencv/opencv 4.10.0 tag tarball | 4.10.0 | b2171af5be6b26f7a06b1229948bbb2bdaa74fcf5cd097e0af6378fce50a6eb9 |
| opencv_contrib（含 wechat_qrcode 模塊） | github.com/opencv/opencv_contrib 4.10.0 tag tarball | 4.10.0 | 65597f8fb8dc2b876c1b45b928bbcc5f772ddbaf97539bf1b737623d0604cba1 |
| 檢測模型 detect.prototxt | WeChatCV/opencv_3rdparty 的 wechat_qrcode 分支（contrib 模塊文檔指向的模型倉庫） | commit 3487ef7cde71d93c6a01bb0b84aa0f22c6128f6b | e8acfc395caf443a47f15686a9b9207b36cb8f7e6ceb8fbaf6466665e68a9466 |
| 檢測模型 detect.caffemodel | 同上 | 同上 | cc49b8c9babaf45f3037610fe499df38c8819ebda29e90ca9f2e33270f6ef809 |
| 超分模型 sr.prototxt | 同上 | 同上 | 8ae41acba97e8b4a8e741ee350481e49b8e01d787193f470a4c95ee1c02d5b61 |
| 超分模型 sr.caffemodel | 同上 | 同上 | e5d36889d8e6ef2f1c1f515f807cec03979320ac81792cd8fb927c31fd658ae3 |

校驗在 CI 裡是硬門：模型在 workflow 的「Fetch WeChat model
files (pinned)」步逐件 sha256sum -c，源碼包在
tools/build-wechat-native.sh 裡同樣驗，任一不符構建直接
失敗。成品 APK 還有一道「Verify WeChat engine is packaged」
檢查，.so 與四件模型缺一即紅——不許悄悄打出一個沒有兜底
引擎的包。

## 構建配方（tools/build-wechat-native.sh）

- 每 ABI（arm64-v8a／armeabi-v7a）一次 CMake 靜態構建：
  BUILD_LIST 只留 core,imgproc,objdetect,dnn,wechat_qrcode
  （objdetect/dnn 的傳遞依賴由 OpenCV 自己帶入），關掉
  tests/perf/examples/Java 綁定/IPP/OpenCL/視頻棧，
  ANDROID_STL=c++_static，平台 android-29。
- 包裝層 native/wechat/：wechat_core.cpp 是唯一的解碼邏
  輯（桌面量測台與 Android JNI 共用同一份，量到的就是出
  貨的）；wechat_jni.cpp 只做參數轉接。鏈成
  libtuxunqr_wechat.so 後 llvm-strip，再放進
  app/src/main/jniLibs/<abi>/（生成物，.gitignore 不入庫）。
- 編譯產物走 CI cache（key 覆蓋 native/** 與構建腳本），
  普通版本推送不重編 OpenCV。
- 模型文件由 workflow 每版下載進 app/src/main/assets/
  wechat/（生成物，不入庫），App 首次用到引擎時複製到
  filesDir 再按路徑打開。

## 純本地自證

- native 側只鏈 OpenCV 靜態庫；wechat_qrcode 與 dnn 的推理
  全是本地數值計算。對 native/wechat/ 全目錄 grep
  `socket|connect|http|curl|URL` 只應命中註釋裡的說明文字，
  不應有任何網絡 API 調用。
- App 的 AndroidManifest 沒有 INTERNET 權限（CI 與本地驗包
  都斷言這一點不變），就算代碼想聯網也出不去。
- 引擎失敗即缺席：.so 加載失敗、模型缺失、native 抛錯，
  任一發生即本次運行內停用（qr/WeChatQrEngine 的 latch），
  鏈路退回雙引擎行為，與 zxing-cpp 橋同款契約。

## 實測

三引擎在同一套 122 張難碼語料上的逐形態命中見
docs/ENGINE_COMPARISON.md 的 v1.0.167 補遺：微信 QR 子集
24 / 34、合成語料並集增益 0、真機難碼才是最終證據——
結論原文在那裡，本文件不另述。調度代價與誤報面復核見
v1.0.168 檢查點記錄。安裝包體積增量以 v1.0.167 檢查點
記錄的成品實測為準。
