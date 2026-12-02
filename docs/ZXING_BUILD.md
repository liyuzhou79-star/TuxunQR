# zxing-cpp 封装的自家构建（v1.0.173 起）

本文件记录 TuxunQR 的主力识别引擎 zxing-cpp 的 Android 封装
为什么从「用官方发布的 AAR」改成「从钉版源码在自家 CI 里
编译」，补丁补了什么，以及怎么验证它与原 AAR 等价。

## 背景：缺口不在核心，在封装的名表

zxing-cpp 核心读 GS1 DataBar 没有问题（官方样本实测见
FORMAT_COVERAGE.md）。卡住的是 Android 封装 JNI 里的
`JavaBarcodeFormatName`（wrappers/android/zxingcpp/src/main/
cpp/ZXingCpp.cpp）：它只映射 19 个家族根格式，而三个 DataBar
reader 回报的是**变体格式**——普通全向回报 DataBarOmni、
堆叠回报 DataBarStk／DataBarStkOmni、扩展堆叠回报
DataBarExpStk。变体不在名表里，JNI 就抛
`std::invalid_argument`，整次读取作废；在 v1.0.172 及以前
的接线里，这会被当成引擎故障、把主力引擎锁存停用一整场，
且那一次读到的其他码也全丢。所以 v1.0.170 的结论是：
封装补上变体映射之前，DataBar 全家不开。

发布的 AAR（io.github.zxing-cpp:android:3.0.2）是预编译
产物，这层代码不在本项目的编译范围内，改不了。封装本体
很小（一个 Kotlin 文件＋一个 JNI cpp＋一个 CMakeLists），
于是 v1.0.173 起改成自家编译，与微信引擎（v1.0.167）的
钉版源码管线同构。

## 构成

- 源码：zxing-cpp v3.0.2 发布 tarball，sha256
  `b063dacf384c7bb93ab2c3eea247cc06b4525330f0efa631907aa3029f7e2144`
  （构建脚本下载时逐字校验；本地留存件与 GitHub 下载件
  哈希一致，已实测对过）。
- 补丁：`native/zxing/ZXingCpp-databar-variants.patch`，
  对 ZXingCpp.cpp 只加四行 case，把四个 DataBar 变体折到
  家族根名（封装既有口径就是家族级回报，如 ISBN 归 EAN_13）：
  - DataBarOmni → `DATA_BAR`
  - DataBarStk → `DATA_BAR`
  - DataBarStkOmni → `DATA_BAR`
  - DataBarExpStk → `DATA_BAR_EXPANDED`
  （DataBar／DataBarExp／DataBarLtd 三名封装原本就有。）
  补丁之外，钉版源码逐字不动。
- Kotlin 侧：封装的 `zxingcpp/BarcodeReader.kt`（Apache-2.0，
  保留版权头）逐字 vendored 进
  `app/src/main/java/zxingcpp/BarcodeReader.kt`；封装自带的
  consumer 规则 `-keep class zxingcpp.** { *; }` 搬进 App 的
  proguard-rules.pro。
- 构建：`tools/build-zxing-native.sh`，CI 里在 Gradle 之前
  跑（结果按两个构建脚本＋`native/**` 的哈希缓存，与微信
  库共用同一个 jniLibs 缓存条目，避免两份缓存互相覆盖
  快照）。编译参数对齐封装自己的发布构建
  （wrappers/android/zxingcpp/build.gradle.kts）：
  RelWithDebInfo（打包前 strip）、NEON 开、
  ANDROID_STL=c++_static、平台 android-29（App 的 minSdk）。
- CI 校验：打包校验步断言双 ABI 的 APK 里各有且只有一份
  `libzxingcpp_android.so`（与微信库同一步）；证书指纹
  断言、权限面与此前一致。

## 等价性证据（v1.0.173 实测）

- 链接面：自编 .so 的 DT_NEEDED 与 AAR 版逐项一致（只链
  liblog／libjnigraphics／libm／libdl／libc，静态 STL）。
- 体积：arm64 自编 strip 后 1,690,472 字节，AAR 版
  1,712,120 字节（差 −21,648，编译器版本差异量级）。
- 名表覆盖：桌面同版核心 reader 对 DataBar 四个官方样本集
  复跑（数字与 FORMAT_COVERAGE.md 的 .170 基线一致），并
  收集全部实际回报的格式名，逐个核对都在补丁后的名表
  覆盖内——变体命中不再有抛掷面。此对表在 v1.0.175 审计
  里机械复跑。
- 行为面：App 侧请求集、确认帧档位、显示名、分类与导出
  全部由单元测试钉死（DataBar173Test、EngineEraChainDrill
  Test 等）；全量演练集复跑零回退。

## 边界

- 升级 zxing-cpp 版本时：先重验 tarball 哈希、补丁是否
  还适用（上游若已补名表，补丁应整份退休）、样本集数字
  与名表覆盖对表，再动版本号。
- 这条管线只解决「回报名表」一层。若将来某个 reader 开始
  回报新的未映射变体，v1.0.174 的引擎健壮性守卫是第二道
  防线（单次读取失败只作废当次、由 Java 回退链接手那一帧；
  引擎成功工作过之后，读取失败再多次也不锁存；只有从未
  成功过且连续失败达阈值才判定 .so 根本损坏而锁存），但
  真正的修法仍是给名表补映射。
