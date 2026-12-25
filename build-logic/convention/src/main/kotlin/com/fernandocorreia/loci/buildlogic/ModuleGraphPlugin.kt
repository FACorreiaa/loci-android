package com.fernandocorreia.loci.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register

/**
 * `assertModuleGraph`: every project-to-project edge outside test configurations must match an allowed pattern
 * (`docs/PLAN.md`, Modules). Features depend on `core` only and meet through routes in `:app`.
 */
class ModuleGraphPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        check(target == target.rootProject) { "loci.module-graph is applied to the root project only" }
        val edges = target.provider {
            target.subprojects
                .flatMap { from ->
                    from.configurations
                        .filterNot { TEST_CONFIGURATION.containsMatchIn(it.name) }
                        .flatMap { c ->
                            c.dependencies.withType(ProjectDependency::class.java).map { "${from.path} -> ${it.path}" }
                        }
                }
                .filterNot { edge -> edge.split(" -> ").let { it[0] == it[1] } }
                .distinct()
                .sorted()
        }
        target.tasks.register<AssertModuleGraphTask>("assertModuleGraph") {
            group = "verification"
            description = "Checks module dependencies against docs/PLAN.md, Modules."
            this.edges.set(edges)
        }
    }

    private companion object {
        val TEST_CONFIGURATION = Regex("(?i)test|detekt|lint")
    }
}

abstract class AssertModuleGraphTask : DefaultTask() {
    @get:Input abstract val edges: ListProperty<String>

    @TaskAction
    fun assertGraph() {
        val all = edges.get()
        val violations = all.filterNot { edge -> ALLOWED.any { it.matches(edge) } }
        if (violations.isNotEmpty()) {
            throw GradleException("Module graph violates docs/PLAN.md, Modules:\n" + violations.joinToString("\n"))
        }
        logger.lifecycle("Module graph OK: ${all.size} edges")
    }

    private companion object {
        /** What `:core:data` stands in front of: screens ask it, never the network or the disk. */
        const val PLATFORM = "network|session|storage|location|notifications|analytics"

        val ALLOWED =
            listOf(
                    ":app -> :(core|feature):.+",
                    ":feature:[a-z]+ -> :core:(domain|proto|data|placeui|designsystem|map|location|session|analytics)",
                    ":core:placeui -> :core:(domain|proto|data|designsystem|map|location|analytics)",
                    ":core:data -> :core:(domain|proto|$PLATFORM)",
                    ":core:domain -> :core:proto",
                    ":core:session -> :core:(domain|proto|network|storage)",
                    ":core:network -> :core:(domain|proto)",
                    ":core:(designsystem|storage|location|notifications|analytics) -> :core:domain",
                    ":core:map -> :core:(domain|designsystem)",
                    ":core:testing -> :core:domain",
                    ":core:screenshot -> :core:designsystem",
                )
                .map(::Regex)
    }
}
