plugins {
    id("loci.core")
    id("loci.compose")
    id("loci.screenshot")
}

dependencies {
    // For the reason a call failed, which every screen shows the same way.
    api(project(":core:domain"))
    testImplementation(project(":core:screenshot"))
}
