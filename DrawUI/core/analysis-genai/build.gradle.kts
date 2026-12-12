plugins {
    id("com.android.library")
}

android {
    namespace = "com.bosz.drawui.core.analysis_genai"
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
}
