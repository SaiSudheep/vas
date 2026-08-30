plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.vas.assistant"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.vas.assistant"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.moonshine.voice)
    implementation(libs.appcompat)
    implementation(libs.material)
}
