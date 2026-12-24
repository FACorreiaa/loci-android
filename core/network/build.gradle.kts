plugins {
    id("loci.core")
    id("loci.hilt")
}

dependencies {
    api(project(":core:domain"))
    api(libs.connect.kotlin)
    implementation(libs.connect.kotlin.okhttp)
    implementation(libs.connect.kotlin.javalite)
    implementation(libs.okhttp)
    testImplementation(project(":core:proto"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
