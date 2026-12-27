import java.util.Properties

plugins { id("com.android.application") }

// A keystore.properties file (never committed) selects the signing key. Without one the
// build uses this computer's debug key, which signed 1.0.
val keys = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "home.cinema.launcher"
    compileSdk = 36
    defaultConfig {
        applicationId = "home.cinema.launcher"
        minSdk = 28
        targetSdk = 28 // the only target device is Fire OS 7 (API 28)
        versionCode = 4
        versionName = "1.1"
    }
    signingConfigs {
        if (keys.containsKey("storeFile")) create("own") {
            storeFile = file(keys.getProperty("storeFile"))
            storePassword = keys.getProperty("storePassword")
            keyAlias = keys.getProperty("keyAlias")
            keyPassword = keys.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("own") ?: signingConfigs.getByName("debug")
        }
    }
    lint { disable += "ExpiredTargetSdkVersion" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies { testImplementation("junit:junit:4.13.2") }
