plugins {
    id("loci.core.jvm")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(libs.javax.inject)
    implementation(libs.kotlinx.serialization.json)
}
