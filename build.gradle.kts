// Root build configuration for the UCMAS abacus learning MVP.
// Plugin versions are pinned here so every module inherits one consistent toolchain.
plugins {
    id("com.android.application") version "8.4.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    id("org.jetbrains.kotlin.jvm") version "1.9.24" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "1.9.24" apply false
    id("com.google.devtools.ksp") version "1.9.24-1.0.20" apply false
    // G11 (ADR-18): golden/pixel-diff screenshots on the JVM (Robolectric native graphics)
    id("io.github.takahirom.roborazzi") version "1.11.0" apply false
}
