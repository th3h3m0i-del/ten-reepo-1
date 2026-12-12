plugins {
    id("com.android.library")
}

android {
    namespace = "com.bosz.drawui.core.domain"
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
    implementation(project(":core:common"))
    implementation(project(":core:model"))
}
