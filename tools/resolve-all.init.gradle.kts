// For update-dependencies.sh.
allprojects {
    // Everything any configuration could ask for, so that each file gets a checksum.
    tasks.register("resolveEverything") {
        notCompatibleWithConfigurationCache("runs once, by hand")
        doLast {
            configurations
                .filter { it.isCanBeResolved }
                .forEach { runCatching { it.incoming.artifactView { lenient(true) }.artifacts.artifactFiles.files } }
        }
    }
    // The tools with a build per system: CI is Linux, a developer's machine may not be.
    tasks.register("resolveOtherSystems") {
        notCompatibleWithConfigurationCache("runs once, by hand")
        doLast {
            val aapt2 = providers.gradleProperty("aapt2").get()
            val protoc = providers.gradleProperty("protoc").get()
            val tools =
                listOf("linux", "osx", "windows").map { "com.android.tools.build:aapt2:$aapt2:$it" } +
                    listOf("linux-x86_64", "osx-aarch_64", "windows-x86_64").map {
                        "com.google.protobuf:protoc:$protoc:$it@exe"
                    }
            tools.forEach { configurations.detachedConfiguration(dependencies.create(it)).files }
        }
    }
}
