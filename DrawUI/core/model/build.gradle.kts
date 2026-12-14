plugins {
    id("com.android.library")
}

android {
    namespace = "com.bosz.drawui.core.model"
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
    testImplementation("junit:junit:4.13.2")
}
