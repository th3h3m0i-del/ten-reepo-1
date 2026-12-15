plugins {
    id("com.android.library")
}

android {
    namespace = "com.bosz.drawui.core.analysis_vision"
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
    implementation("org.opencv:opencv:5.1.0")
}
