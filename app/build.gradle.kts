import java.util.Properties

plugins {
    id("loci.android.application")
    id("loci.compose")
    id("loci.hilt")
    id("loci.screenshot")
    alias(libs.plugins.kotlin.serialization)
}

/** Keys and passwords, never in git: `secrets.properties` here, environment variables with the same names on CI. */
val secrets =
    Properties().apply {
        val text = providers.fileContents(rootProject.layout.projectDirectory.file("secrets.properties")).asText
        text.orNull?.let { load(it.reader()) }
    }

fun secret(name: String): String? =
    providers.environmentVariable(name).orNull ?: secrets.getProperty(name)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.fernandocorreia.loci"
    defaultConfig {
        applicationId = "com.fernandocorreia.loci"
        versionCode = 1
        versionName = "0.1.0"
    }
    buildFeatures { buildConfig = true }
    // English only, as on iOS: leaves out the libraries' other languages.
    androidResources { localeFilters += "en" }
    // Without the upload key the release build is unsigned, which is enough to check it.
    val upload =
        secret("UPLOAD_KEYSTORE")?.let { keystore ->
            signingConfigs.create("upload") {
                storeFile = rootProject.file(keystore)
                storePassword = secret("UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = secret("UPLOAD_KEY_ALIAS")
                keyPassword = secret("UPLOAD_KEY_PASSWORD")
            }
        }
    buildTypes {
        val api = "https://api.lociai.fyi"
        // Another server for a build that is never uploaded: -Ploci.api=http://10.0.2.2:8000
        val testApi = providers.gradleProperty("loci.api").getOrElse(api)
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "API_URL", "\"$testApi\"")
        }
        release {
            buildConfigField("String", "API_URL", "\"$api\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = upload
        }
        // The release code, signed with the debug key, to run on an emulator. Never uploaded. It copies `release`, so
        // it must come after it.
        create("minified") {
            initWith(getByName("release"))
            applicationIdSuffix = ".minified"
            buildConfigField("String", "API_URL", "\"$testApi\"")
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }
}

androidComponents {
    // A build type that copies `release` before `release` is configured gets no R8 and still builds. Fail instead.
    onVariants { check(it.buildType == "debug" || it.isMinifyEnabled) { "${it.name} must run R8" } }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:session"))
    implementation(project(":core:storage"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:settings"))
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.activity.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.lifecycle.viewmodel.navigation3)
    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)
    testImplementation(project(":core:screenshot"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
}
