plugins {
    id("loci.core")
    id("loci.hilt")
}

dependencies {
    api(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:proto"))
    implementation(project(":core:session"))
    testImplementation(libs.kotlinx.coroutines.test)
}
