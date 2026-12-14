plugins {
    id("com.android.library")
}

android {
    namespace = "com.bosz.drawui.core.data"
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
    implementation(project(":core:domain"))
    implementation(project(":core:database"))
    implementation(project(":core:datastore"))
    implementation(project(":core:filesystem"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
}
