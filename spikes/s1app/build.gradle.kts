plugins { id("com.android.application") }

android {
    namespace = "s1app"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.fernandocorreia.loci.spike.s1"
        minSdk = 28
        targetSdk = 37
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

kotlin { jvmToolchain(21) }

dependencies {
    implementation(project(":proto"))
    implementation("com.connectrpc:connect-kotlin-okhttp:0.10.0")
    implementation("com.connectrpc:connect-kotlin-google-javalite-ext:0.10.0")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
}
