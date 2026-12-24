pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "loci-spikes"

include(":proto", ":s1")

project(":proto").projectDir = file("../core/proto")
