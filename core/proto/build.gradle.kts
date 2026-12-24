plugins {
    id("org.jetbrains.kotlin.jvm")
    id("com.google.protobuf")
}

kotlin { jvmToolchain(21) }

dependencies {
    api("com.google.protobuf:protobuf-kotlin-lite:4.37.1")
    api("com.connectrpc:connect-kotlin:0.10.0")
}

// The protobuf plugin adds an OS classifier to every artifact, and Connect's generator is a plain jar without
// one, so the jar is resolved here and protoc is given a script that starts it.
val connectGenerator: Configuration by configurations.creating { isCanBeConsumed = false }

dependencies { connectGenerator("com.connectrpc:protoc-gen-connect-kotlin:0.10.0") }

@CacheableTask
abstract class GeneratorLauncher : DefaultTask() {
    @get:Classpath abstract val classpath: ConfigurableFileCollection

    @get:Internal abstract val java: Property<String>

    @get:OutputFile abstract val script: RegularFileProperty

    @TaskAction
    fun write() {
        val file = script.get().asFile
        val main = "com.connectrpc.protocgen.connect.Main"
        file.writeText("#!/bin/sh\nexec \"${java.get()}\" -cp \"${classpath.asPath}\" $main \"$@\"\n")
        file.setExecutable(true)
    }
}

val connectLauncher =
    tasks.register<GeneratorLauncher>("connectLauncher") {
        classpath.from(connectGenerator)
        java = javaToolchains.launcherFor(project.java.toolchain).map { it.executablePath.asFile.path }
        script = layout.buildDirectory.file("connect-generator/protoc-gen-connect-kotlin")
    }

protobuf {
    protoc { artifact = "com.google.protobuf:protoc:4.37.1" }
    plugins {
        create("connect") {
            path = layout.buildDirectory.file("connect-generator/protoc-gen-connect-kotlin").get().asFile.path
        }
    }
    generateProtoTasks {
        all().configureEach {
            dependsOn(connectLauncher)
            addIncludeDir(files("imports"))
            builtins {
                named("java") { option("lite") }
                create("kotlin") { option("lite") }
            }
            plugins {
                create("connect") {
                    option("generateCallbackMethods=false")
                    option("generateCoroutineMethods=true")
                }
            }
        }
    }
}
