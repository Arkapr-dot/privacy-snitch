plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Values come from ~/.gradle/gradle.properties or ORG_GRADLE_PROJECT_* variables, never from this repository.
val uploadSigning = listOf("privacySnitchStoreFile", "privacySnitchStorePassword", "privacySnitchKeyAlias")
    .associateWith { providers.gradleProperty(it).orNull }
val hasUploadSigning = uploadSigning.values.any { it != null }
if (hasUploadSigning) {
    val missing = uploadSigning.filterValues { it.isNullOrBlank() }.keys
    require(missing.isEmpty()) { "Release signing is incomplete. Missing: ${missing.joinToString()}" }
}

android {
    namespace = "com.privacysnitch.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.privacysnitch.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 7
        versionName = "0.5.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "distribution"
    productFlavors {
        // For Google Play: without the local VPN that shows server lookups, and without internet access.
        create("play") {
            dimension = "distribution"
            isDefault = true
        }
        // Everything, for installing outside the store.
        create("full") {
            dimension = "distribution"
            versionNameSuffix = "-full"
        }
    }

    signingConfigs {
        if (hasUploadSigning) {
            create("upload") {
                storeFile = file(uploadSigning.getValue("privacySnitchStoreFile")!!)
                storePassword = uploadSigning.getValue("privacySnitchStorePassword")
                keyAlias = uploadSigning.getValue("privacySnitchKeyAlias")
                // PKCS12 keystores use one password for the store and the key.
                keyPassword = uploadSigning.getValue("privacySnitchStorePassword")
            }
        }
    }

    buildTypes {
        release {
            // Without the properties, release builds stay unsigned.
            signingConfig = signingConfigs.findByName("upload")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
        // The release build in every way except the signature, so it can be tried on a phone or an emulator.
        create("preview") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}