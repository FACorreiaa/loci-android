plugins {
    id("loci.core")
    id("loci.compose")
    id("loci.screenshot")
}

dependencies { testImplementation(project(":core:screenshot")) }
