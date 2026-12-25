pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "loci"

include(":app")

include(":core:proto", ":core:designsystem", ":core:screenshot")

include(":core:domain", ":core:storage", ":core:network", ":core:session", ":core:data")

include(":feature:auth", ":feature:settings")

include(":detekt-rules")

project(":detekt-rules").projectDir = file("build-logic/detekt-rules")
