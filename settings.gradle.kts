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

include(":upstream-launcher")
project(":upstream-launcher").projectDir = file(".reference/cleanyourtv/launcher/app")

include(":addon-bluetooth-toggle")
project(":addon-bluetooth-toggle").projectDir = file(".reference/cleanyourtv/addons/bluetooth-toggle/app")

include(":upstream-freemytv")
