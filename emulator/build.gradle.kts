// A small second app that uses the camera, the microphone and the network, so that tests on a real
// Android can check what Privacy Snitch notices. It is never part of the published app.
plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.privacysnitch.probe"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.privacysnitch.probe"
        minSdk = 26
        // Android 17 restricts local addresses for apps that target it, and the test server is local.
        targetSdk = 36
        versionCode = 1
        versionName = "1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.uiautomator)
}
