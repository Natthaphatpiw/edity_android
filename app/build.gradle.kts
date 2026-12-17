import java.util.Properties
import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// keystore.properties (git-ignored): storeFile, storePassword, keyAlias, keyPassword
val keystore = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { f ->
    Properties().apply { f.inputStream().use(::load) }
}

// -Pedity.local: a release build that talks to the local servers, to try the shrunk app without touching production
fun Map<*, *>.getValueForPush(key: String) = requireNotNull(this[key]).toString()
val local = providers.gradleProperty("edity.local").isPresent

android {
    namespace = "com.edity.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.edity.app"
        // FirebaseInitProvider reads Android string resources. Keep the offline build usable without a Firebase project.
        val config = rootProject.file("app/google-services.json")
        if (config.isFile) {
            val settings = JsonSlurper().parse(config) as Map<*, *>
            val projectInfo = settings["project_info"] as Map<*, *>
            val client = (settings["client"] as List<*>).filterIsInstance<Map<*, *>>().first {
                val info = it["client_info"] as Map<*, *>
                (info["android_client_info"] as Map<*, *>)["package_name"] == applicationId
            }
            val apiKey = ((client["api_key"] as List<*>).first() as Map<*, *>)["current_key"]
            resValue("string", "google_api_key", requireNotNull(apiKey).toString())
            resValue("string", "google_app_id", (client["client_info"] as Map<*, *>).getValueForPush("mobilesdk_app_id"))
            resValue("string", "gcm_defaultSenderId", projectInfo.getValueForPush("project_number"))
            resValue("string", "project_id", projectInfo.getValueForPush("project_id"))
        }
        minSdk = 26
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 1
        versionName = "1.0.0"
        // both interface languages the system parts may speak; everything of ours is Thai
        androidResources.localeFilters += listOf("th", "en")
        // debug only: the machine with the local servers as the phone sees it. A real phone: -Pedity.host=localhost and adb reverse
        buildConfigField("String", "DEV_HOST", "\"${providers.gradleProperty("edity.host").getOrElse("10.0.2.2")}\"")
    }

    signingConfigs {
        if (keystore != null) create("store") {
            storeFile = rootProject.file(keystore.getProperty("storeFile"))
            storePassword = keystore.getProperty("storePassword")
            keyAlias = keystore.getProperty("keyAlias")
            keyPassword = keystore.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug { buildConfigField("boolean", "LOCAL", "true") }
        release {
            buildConfigField("boolean", "LOCAL", "$local")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // without a store key the apk is signed with the debug key, so one can always be built and passed around
            signingConfig = signingConfigs.getByName(if (keystore != null) "store" else "debug")
        }
    }

    if (local) sourceSets["release"].res.directories += "src/debug/res" // plain http to this machine

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging.resources.excludes += setOf("META-INF/*.version", "META-INF/**/LICENSE*", "kotlin/**", "DebugProbesKt.bin")
}

// The build must work with --offline. ARCHITECTURE.md, "Libraries", says why each line is here.
configurations.configureEach {
    exclude("androidx.customview", "customview-poolingcontainer") // stand-in under java/androidx/customview
    exclude("androidx.graphics", "graphics-path") // only Path.iterator() needs it: do not call it
    exclude("androidx.lifecycle", "lifecycle-process") // only the emoji font loader needs it, which is off
    // empty shells since their functions moved into the main library
    exclude("androidx.savedstate", "savedstate-ktx")
    exclude("androidx.collection", "collection-ktx")
    exclude("androidx.lifecycle", "lifecycle-viewmodel-ktx")
    resolutionStrategy.force(
        "androidx.emoji2:emoji2:1.3.0",
        "androidx.profileinstaller:profileinstaller:1.3.1",
        "androidx.autofill:autofill:1.3.0",
        "org.jetbrains.kotlinx:kotlinx-serialization-core:1.6.3",
        "org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3",
        "org.jetbrains.kotlin:kotlin-stdlib-jdk7:2.2.10",
        "org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.2.10",
    )
}

dependencies {
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.animation)
    implementation(libs.compose.runtime)
    implementation(libs.activity.ktx)
    implementation(libs.core.ktx)
    implementation(libs.exif)
    testImplementation(libs.junit)
    androidTestImplementation(libs.test.runner)
    implementation(libs.core.splashscreen)
    // The manifest references InitializationProvider directly to remove two initializers.
    implementation(libs.startup.runtime)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.coroutines.android)
    implementation(libs.serialization.json)
    implementation(libs.okhttp)
    // "ดำเนินการต่อด้วย Google"
    implementation(libs.credentials)
    implementation(libs.credentials.play)
    implementation(libs.googleid)
    implementation(libs.firebase.messaging)
}
