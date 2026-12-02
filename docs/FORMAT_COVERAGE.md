# 格式覆盖审计（v1.0.170，v1.0.173 更新 DataBar 结论）

本文件记录 TuxunQR 识别格式集的来历与边界：哪些格式开、哪些不开，
每个结论的证据是什么。识别侧的结论以钉版 zxing-cpp 3.0.2 源码实读
＋其官方 v3.0.2 测试样本实测为准（量测台：
`hidden/local_tests/bench/formats56/`，桌面阅读器与出货核心同源同版）。

## 现行格式集（19 种）

主力 zxing-cpp 请求 19 种；Java 回退链请求其中 14 种（Micro QR 与
rMQR 在 Java ZXing 3.5.3 里没有 reader、也没有枚举常量；GS1
DataBar 三名在 Java 枚举里只有旧名 RSS_14／RSS_EXPANDED、本 App
从未请求——五者都只能由 cpp 主力认，主力在场时无感，主力缺席时
这五格退化，与噪点码的「自家格式只有自家链认」同理）。

QR、Micro QR、rMQR、Data Matrix、PDF417、Aztec、MaxiCode、
EAN-13、EAN-8、UPC-A、UPC-E、Code 128、Code 39、Code 93、ITF、
Codabar、GS1 DataBar、GS1 DataBar Expanded、GS1 DataBar Limited。
另有自家噪点码（见 NOISE_CODE_FORMAT.md）。

## 逐个结论：封装暴露而曾未开的 7 个

核心 `core/src/BarcodeFormat.h` 的可读格式表比 App 的清单长得多，
但 Android 封装（`zxingcpp.BarcodeReader.Format`）只暴露 21 个名字。
封装暴露而 v1.0.170 之前没开的共 7 个，逐个结论如下。

### 开：Micro QR（MICRO_QR_CODE）
- 官方样本集 microqrcode-1：10 张中 9 张内容逐字对（1 张实拍 .jpg
  未认出，属难图而非误认）。
- 核心回報格式 MicroQRCode，封装 JNI 名表（ZXingCpp.cpp 的
  JavaBarcodeFormatName）有 MICRO_QR_CODE，端到端载得动。

### 开：rMQR（RMQR_CODE）
- 官方样本集 rmqrcode-1：3/3 内容逐字对。回報 RMQRCode → RMQR_CODE
  在 JNI 名表内。

### 开：MaxiCode（MAXICODE）
- 官方样本集 maxicode-1 的合成样本（MODE2–MODE6、Wikipedia、
  mixed-sets）内容对上（.txt 里的控制字符在阅读器输出中以图形符
  呈现，逐字节同）；实拍集 maxicode-2 为 0/4——如实记录：打印件
  可读、真实照片难读，去留以「合成可读＋JNI 安全＋误报面为零」
  为据开，识别力不吹。
- 已知怪癖：样本 mode4-mixed-ecis（ECI 测试图，无 .txt 期望）会
  回報一个空文本命中。App 在 ZxingCppEngine.convert 对
  「MaxiCode＋空文本」单格丢弃，其余格式行为不变。
- 回報 MaxiCode → MAXICODE 在 JNI 名表内。

### 开（v1.0.173）：GS1 DataBar 全家（DATA_BAR / DATA_BAR_EXPANDED / DATA_BAR_LIMITED）
- 核心读得很好：官方样本 plain 模式内容逐字对（rss14-1 照片
  8/10、rss14-2 stacked 6/7、databarltd-1 2/2、expanded 与
  expanded-stacked 集均可读）。v1.0.170 时问题不在读，在「回报
  怎么送回 Kotlin」：
- DataBar 的三个 reader 回報的是**变体格式**：普通全向码回报
  DataBarOmni、堆叠回报 DataBarStk、扩展堆叠回报 DataBarExpStk
  （ODDataBarReader.cpp / ODDataBarExpandedReader.cpp 实读）。
  而封装 JNI 的 JavaBarcodeFormatName 只认 DataBar / DataBarExp /
  DataBarLtd 三个名字，变体一律 `throw std::invalid_argument`；
  异常在 native 读里被转成 Java 异常，Kotlin 侧按引擎故障处理，
  **会把 zxing-cpp 主力引擎锁存停用一整场**，且那一次读到的其他
  码也全丢。
- 没有安全的子集请求：ODReader.cpp 里三个 DataBar reader 的构造
  门槛都含 symbology 根 DataBar，hasFormat 按 symbology 等价判定，
  请求任何一个 DataBar 名字都会把三个 reader 全点着，Omni 回报
  照样可能出现。
- v1.0.170 的结论是「钉版封装补上变体映射之前不开」。
  v1.0.173 起封装改为自家编译（钉版源码＋随仓补丁，管线与
  证据见 docs/ZXING_BUILD.md）：补丁给名表补上四个变体
  （DataBarOmni／DataBarStk／DataBarStkOmni → DATA_BAR、
  DataBarExpStk → DATA_BAR_EXPANDED），变体命中不再抛掷，
  三名正式开启识别（只开识别、制作侧不加——用户口径）。
  桌面核心 reader 复跑四个 DataBar 样本集，数字与 .170 基线
  一致，实际回报的格式名逐个核对都在补丁后名表内。

### 不开：DX Film Edge（DX_FILM_EDGE）
- 官方样本 dxfilmedge-1 三张中一张内容误读（读出 36-2/20A，
  期望 36-2/21）——干净样本尚且读错一位。
- 它是胶片边缘的印字（帧号/厂标），与扫码 App 的场景无关，
  收益为零。误读证据＋零收益，不开。

### 封装根本没暴露的（请求都无从谈起）
Code 32（意大利药品码）、PZN（德国药品编码）、ITF-14、ISBN、
EAN-2/EAN-5 附加码、Aztec Rune、Compact/Micro PDF417、QR Code
Model 1 等只存在于核心枚举，封装 Format 枚举里没有名字。
另经源码实读确认：现行 13 种原有格式的 reader 从不回报变体
格式（Code39/ITF/EAN/Aztec/PDF417 的 reader 均只回报族根格式），
原有格式集没有同样的 JNI 隐患。

### 引擎不支持的：汉信码等
zxing-cpp 3.0.2 核心枚举里没有汉信码（Han Xin Code），Java ZXing
也没有；微信模型只管 QR。2026-12 复查时未找到可直接用的、许可证
清晰且在维护的开源汉信码解码实现达到可集成水平——结论：暂不
支持，FAQ 如实写明。若将来出现可用的实现（或 zxing-cpp 官方
支持），按本文件同样的样本＋JNI 双证流程再议。

## 内容层辨识（v1.0.170 新增，载体不变、只给内容命名）

判定逻辑在 `qr/MedicalCodeLogic.kt`，口径与登录授权码表一致：
证据查实才认、宁可少认不可误认、误认负例钉死在单元测试里。
辨识只说明「格式相符」，App 无 INTERNET 权限，查不了真伪——
结果页文案明写这一点。

### 药品追溯码（电子监管码）
判定：载体 Code 128 且内容恰为 20 位数字、首位 8。
依据：
- 「码上放心」追溯平台《药品追溯码印刷规范》（2020 年 1.4 版，
  该平台承接原药品电子监管码体系）：「追溯码是由 20 位数字加密
  编码，采用 Code 128C 一维条码」，人眼识读示例 81234 12345
  67890 12345，条码类型 Code 128C、数字数据长度 20 位。
- 国家药监局 NMPAB/T 1002-2019《药品追溯码编码要求》：药品
  追溯码「代码长度为 20 个字符，前 7 位为药品标识码」，或符合
  ISO 相关国际标准（如 GS1）的编码规则；标准要求含校验位，但
  其算法未在找到的公开来源中给出，故不作判定门槛。
- 原国家食药监总局 2015 年药品电子监管公告及多方文献：电子
  监管码为 20 位数字、一维条码载体、「一件一码」。
未收的变体：有厂商文章提到以 UCC/EAN-128 的 AI(21) 承载监管码，
仅单一厂商来源、证据薄，不收（GS1 串另有下面的 UDI 判定面）。

### 医疗器械 UDI（GS1 应用标识符）
判定：载体为 Code 128 / Data Matrix / QR 之一，且内容能按 GS1
元素串严格解析：首元素 AI(01)＋14 位 GTIN（GS1 校验位实算
通过），其后元素全落在已知 AI 表内（定长日期类 11/12/13/15/
16/17、变体 20；变长 10/21/30/37/240/241/250/251 以 GS 分隔符
或串尾收束），全串恰好消费完，日期字段月/日合法，且至少含
AI(10) 批号或 AI(21) 序列号之一（UDI 的生产标识）。
结果页拆出 GTIN、批号、序列号、有效期、生产日期展示。
同一 GS1 形状也用于 GS1 路线的药品追溯码，结果页文案如实
并列说明，不把话说死。
