buildscript {
    configurations.classpath {
        resolutionStrategy.force("org.apache.commons:commons-compress:1.25.0")
    }
}

plugins {
    base
    id("com.android.application") version "8.7.3" apply false
    kotlin("android") version "2.0.21" apply false
    kotlin("plugin.compose") version "2.0.21" apply false
}

tasks.register("buildAndroid") {
    group = "build"
    description = "Builds the Android debug APK."
    dependsOn(":apps:android:assembleDebug")
}
