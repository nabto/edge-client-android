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

rootProject.name = "Edge Client Android"
include(":library")
include(":manual-tests")
include(":library-ktx")
include(":iam-util")
include(":iam-util-ktx")
include(":testdata")
// The JNA spike is opt-in (-PjnaSpike=true), so the main build and its
// `./gradlew test` do not download the client SDK release.
if (providers.gradleProperty("jnaSpike").orNull == "true") {
    include(":jna-spike:core")
    include(":jna-spike:app")
}
