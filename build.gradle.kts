// Top-level build file
plugins {
    id("com.android.application") version "9.5.3" apply false
    // No org.jetbrains.kotlin.android here either: AGP 9
    // compiles Kotlin itself and rejects that plugin.
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
}
