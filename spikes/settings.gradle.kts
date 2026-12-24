pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "loci-spikes"

include(":proto", ":s1", ":s1app")

project(":proto").projectDir = file("../core/proto")
