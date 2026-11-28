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
        maven { url = java.net.URI.create("https://jitpack.io") }
    }
}

rootProject.name = "TV-Cleaner"
include(":app")
include(":core:model")
include(":core:adb")
include(":core:data")
include(":core:catalog")
include(":core:operations")
include(":feature:launcher")
include(":feature:diagnostics")
include(":poc:adb")
