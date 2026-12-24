plugins { `kotlin-dsl` }

group = "com.fernandocorreia.loci.buildlogic"

kotlin { jvmToolchain(21) }

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
    compileOnly(libs.ksp.gradle.plugin)
    compileOnly(libs.hilt.gradle.plugin)
    compileOnly(libs.roborazzi.gradle.plugin)
    compileOnly(libs.spotless.gradle.plugin)
    compileOnly(libs.detekt.gradle.plugin)
}

gradlePlugin {
    plugins {
        fun add(id: String, impl: String) =
            register(id) {
                this.id = id
                implementationClass = "com.fernandocorreia.loci.buildlogic.$impl"
            }
        add("loci.android.application", "AndroidApplicationPlugin")
        add("loci.android.library", "AndroidLibraryPlugin")
        add("loci.kotlin.jvm", "KotlinJvmPlugin")
        add("loci.compose", "ComposePlugin")
        add("loci.hilt", "HiltPlugin")
        add("loci.screenshot", "ScreenshotPlugin")
        add("loci.core", "CorePlugin")
        add("loci.core.jvm", "CoreJvmPlugin")
        add("loci.feature", "FeaturePlugin")
        add("loci.quality", "QualityPlugin")
        add("loci.module-graph", "ModuleGraphPlugin")
    }
}
