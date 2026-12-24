package com.fernandocorreia.loci.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature: its screens and view models in one Android module. The rules live in `:core:domain`, shared state in
 * `:core:data`. Add the other `core` modules per feature, as used.
 */
class FeaturePlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("loci.android.library")
            pluginManager.apply("loci.compose")
            pluginManager.apply("loci.hilt")
            pluginManager.apply("loci.screenshot")
            dependencies { add("implementation", project(":core:designsystem")) }
        }
}
