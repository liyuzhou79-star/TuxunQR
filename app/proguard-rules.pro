# ZXing core is reflection-free; keep its public entry points so R8
# cannot rename away the classes the app calls directly.
-keep class com.google.zxing.** { *; }

# CameraX binds camera2 implementations reflectively.
-keep class androidx.camera.camera2.** { *; }
-dontwarn androidx.camera.camera2.**
