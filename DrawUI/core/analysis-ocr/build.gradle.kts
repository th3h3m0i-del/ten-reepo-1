plugins {
    id("com.android.library")
}

android {
    namespace = "com.bosz.drawui.core.analysis_ocr"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    defaultConfig {
        minSdk = 37
    }
}

dependencies {
    implementation(project(":core:analysis-api"))
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
