plugins {
    id("com.android.library")
}

android {
    namespace = "com.bosz.drawui.core.analysis"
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
    api(project(":core:analysis-api"))
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")

    testImplementation("junit:junit:4.13.2")
}
