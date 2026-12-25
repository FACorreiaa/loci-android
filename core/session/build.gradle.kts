plugins {
    id("loci.core")
    id("loci.hilt")
}

dependencies {
    api(project(":core:domain"))
    api(project(":core:storage"))
    implementation(project(":core:network"))
    implementation(project(":core:proto"))
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
