plugins {
    id("com.android.library")
}

android {
    namespace = "com.bosz.drawui.core.execution"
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
    implementation("androidx.work:work-runtime-ktx:2.12.0")
}
