import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing: put your KN key details in keystore.properties (never commit it).
// storeFile=kn-upload.jks  storePassword=...  keyAlias=kn-upload  keyPassword=...
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasReleaseKey = keystoreProps.getProperty("storeFile") != null

android {
    namespace = "com.kuroneko.fruitylauncher"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kuroneko.fruitylauncher"
        minSdk = 29          // Android 10, what the Galaxy A12 shipped with
        targetSdk = 36          // Android 16: what Google Play requires for new apps and updates
        versionCode = 6
        versionName = "0.6.0"
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    // full: the Spotify card uses notification access and shows the cover. lite: it listens to
    // Spotify's own broadcasts instead (no cover), because some phones' Play Protect blocks apps
    // with notification access when they're installed from a file. Same app id, so either one
    // installs over the other and keeps the settings.
    flavorDimensions += "features"
    productFlavors {
        create("full") {
            dimension = "features"
            buildConfigField("boolean", "SPOTIFY_ACCESS", "true")
        }
        create("lite") {
            dimension = "features"
            versionNameSuffix = "-lite"
            buildConfigField("boolean", "SPOTIFY_ACCESS", "false")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Uses the KN release key when keystore.properties exists, otherwise the debug key.
            signingConfig = signingConfigs.getByName(if (hasReleaseKey) "release" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        warningsAsErrors = false
        abortOnError = true
    }
}

// Google Play only accepts an app bundle signed with your own upload key. Stop early with a clear
// message instead of building a bundle signed with the debug key (Play would reject it).
gradle.taskGraph.whenReady {
    if (!hasReleaseKey && allTasks.any { it.name == "bundleFullRelease" || it.name == "bundleLiteRelease" }) {
        throw GradleException(
            "No release key. Add keystore.properties pointing at your upload key (see README, Release signing)."
        )
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    // Shizuku: ADB-level commands (force stop, disable apps, lock) without root
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    testImplementation("junit:junit:4.13.2")
}
