plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.higorhgon.devmodetoggle"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.higorhgon.devmodetoggle"
        minSdk = 26
        targetSdk = 37
        // CI release builds pass -PversionCode / -PversionName (see .github/workflows/release.yml).
        versionCode = providers.gradleProperty("versionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("versionName").orNull ?: "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
}

dependencies {
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)

    testImplementation(libs.junit)
}
