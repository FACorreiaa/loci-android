plugins {
    id("loci.core")
    id("loci.compose")
    id("loci.screenshot")
}

dependencies {
    // For the reason a call failed, which every screen shows the same way.
    api(project(":core:domain"))
    // Only its encoder, for LociQrCode.
    implementation(libs.zxing.core)
    testImplementation(project(":core:screenshot"))
}
