buildscript {
    configurations.classpath {
        // the offline cache holds this version; the Android plugin would ask for a newer one it does not need
        resolutionStrategy.force("org.jetbrains.kotlin:kotlin-reflect:2.2.10")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
