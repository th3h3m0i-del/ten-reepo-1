pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "DrawUI"
include(":app")
include(":core:common")
include(":core:model")
include(":core:domain")
include(":core:designsystem")
include(":core:navigation")
include(":core:data")
include(":core:database")
include(":core:datastore")
include(":core:filesystem")
include(":core:analysis-api")
include(":core:analysis")
include(":core:analysis-accessibility")
include(":core:analysis-vision")
include(":core:analysis-ocr")
include(":core:analysis-genai")
include(":core:platform-capture")
include(":core:platform-accessibility")
include(":core:platform-overlay")
include(":core:termux-bridge")
include(":core:platform-adb")
include(":core:device-capabilities")
include(":core:session")
include(":core:execution")
include(":core:export-image")
include(":core:export-json")
include(":feature:home")
include(":feature:build")
include(":feature:flow")
include(":feature:template")
include(":feature:vault")
include(":feature:live-session")
include(":feature:permissions")
include(":feature:settings")
