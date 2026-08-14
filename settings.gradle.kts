pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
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

rootProject.name = "Mizwala"

// :core holds the astronomy and the seasonal-hour model. It is a plain Kotlin library with
// no Android dependencies, so it can be compiled and unit tested without the Android SDK:
//
//     ./gradlew :core:test
//
include(":core")
include(":app")
