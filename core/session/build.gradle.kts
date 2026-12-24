plugins {
    id("loci.core")
    id("loci.hilt")
}

dependencies {
    api(project(":core:storage"))
    implementation(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:proto"))
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
