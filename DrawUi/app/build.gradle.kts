plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

fun signingProp(envKey: String, propKey: String): String? =
    providers.environmentVariable(envKey).orNull
        ?: providers.gradleProperty(propKey).orNull
        ?: System.getenv(envKey)

val relStorePath = signingProp("AB_KEYSTORE_PATH", "ab.keystore.path")
val relStorePass = signingProp("AB_KEYSTORE_PASS", "ab.keystore.pass")
val relKeyAlias = signingProp("AB_KEY_ALIAS", "ab.key.alias")
val relKeyPass = signingProp("AB_KEY_PASS", "ab.key.pass")
val hasReleaseSigning = !relStorePath.isNullOrBlank()
    && !relStorePass.isNullOrBlank()
    && !relKeyAlias.isNullOrBlank()
    && !relKeyPass.isNullOrBlank()

android {
    namespace = "com.bosz.drawui"
    buildToolsVersion = "37.0.0"

    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.bosz.drawui"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(relStorePath!!)
                storePassword = relStorePass
                keyAlias = relKeyAlias
                keyPassword = relKeyPass
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    implementation(libs.opencv)
    implementation(libs.org.json)
}
