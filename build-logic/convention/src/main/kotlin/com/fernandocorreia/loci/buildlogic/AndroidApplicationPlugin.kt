package com.fernandocorreia.loci.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

class AndroidApplicationPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("loci.quality")
            extensions.configure<ApplicationExtension> {
                configureAndroid()
                lint { configureLint(target) }
                defaultConfig.targetSdk = TARGET_SDK
            }
            // app/gradle.lockfile lists what ships. gradle/verification-metadata.xml covers everything the build uses.
            configurations
                .named { it == "releaseRuntimeClasspath" }
                .configureEach { resolutionStrategy.activateDependencyLocking() }
            configureKotlin()
            dependencies {
                add("testImplementation", platform(lib("junit-bom")))
                add("testImplementation", lib("junit-jupiter"))
                add("testRuntimeOnly", lib("junit-platform-launcher"))
            }
            tasks.withType<Test>().configureEach { useJUnitPlatform() }
            limitTestTime()
        }
}
