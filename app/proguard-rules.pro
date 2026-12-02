# ZXing core is reflection-free; keep its public entry points so R8
# cannot rename away the classes the app calls directly.
-keep class com.google.zxing.** { *; }

# The zxing-cpp wrapper (vendored Kotlin + in-house JNI build
# since v1.0.173) is reached from native code by class and
# method name; this is the wrapper's own consumer rule, carried
# over from the AAR it replaces.
-keep class zxingcpp.** { *; }

# The WeChat fallback engine is reached from native code by
# JNI name lookup (Java_com_tuxunqr_android_qr_WeChatQrEngine_*):
# R8 must not rename the class or its native methods.
-keep class com.tuxunqr.android.qr.WeChatQrEngine { *; }

# CameraX binds camera2 implementations reflectively.
-keep class androidx.camera.camera2.** { *; }
-dontwarn androidx.camera.camera2.**
