pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
val coreLibsDir = file("core")

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("$coreLibsDir/gradle/libs.versions.toml"))
        }
        create("appLibs") {
            from(files("gradle/app.versions.toml"))
        }
    }
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "DeviceInfo"
include(":app")

// Core - pure kotlin without business logic
include(":core:coreutils")
include(":core:coredatalayer")
include(":core:corenetwork")