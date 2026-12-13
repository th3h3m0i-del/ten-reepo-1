plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.bosz.drawui.next"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    defaultConfig {
        ndk {
            abiFilters += "arm64-v8a"
        }

        applicationId = "com.bosz.drawui.next"
        minSdk = 37
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.navigation3:navigation3-ui:1.2.2")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(project(":core:datastore"))
    implementation(project(":core:filesystem"))
    implementation(project(":core:analysis-api"))
    implementation(project(":core:analysis"))
    implementation(project(":core:analysis-accessibility"))
    implementation(project(":core:analysis-vision"))
    implementation(project(":core:analysis-ocr"))
    implementation(project(":core:analysis-genai"))
    implementation(project(":core:platform-capture"))
    implementation(project(":core:platform-accessibility"))
    implementation(project(":core:platform-overlay"))
    implementation(project(":core:termux-bridge"))
    implementation(project(":core:platform-adb"))
    implementation(project(":core:device-capabilities"))
    implementation(project(":core:session"))
    implementation(project(":core:execution"))
    implementation(project(":core:export-image"))
    implementation(project(":core:export-json"))
    implementation(project(":feature:home"))
    implementation(project(":feature:build"))
    implementation(project(":feature:flow"))
    implementation(project(":feature:template"))
    implementation(project(":feature:vault"))
    implementation(project(":feature:live-session"))
    implementation(project(":feature:permissions"))
    implementation(project(":feature:settings"))
}
