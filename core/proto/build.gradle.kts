import org.gradle.work.DisableCachingByDefault

// Generated code only, so none of the convention plugins: spikes/ builds this module too.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.protobuf)
}

kotlin { jvmToolchain(21) }

dependencies {
    api(libs.protobuf.kotlin.lite)
    api(libs.connect.kotlin)
}

// The protobuf plugin adds an OS classifier to every artifact, and Connect's generator is a plain jar without
// one, so the jar is resolved here and protoc is given a script that starts it.
val connectGenerator = configurations.create("connectGenerator") { isCanBeConsumed = false }

dependencies { connectGenerator(libs.connect.generator) }

@DisableCachingByDefault(because = "The script names files on this machine")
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
    protoc { artifact = libs.protobuf.protoc.get().toString() }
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
