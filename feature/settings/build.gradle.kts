plugins { id("loci.feature") }

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:domain"))
    implementation(project(":core:proto"))
    implementation(project(":core:session"))
    implementation(libs.activity.compose)
    implementation(libs.hilt.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    testImplementation(project(":core:screenshot"))
    testImplementation(libs.kotlinx.coroutines.test)
}
