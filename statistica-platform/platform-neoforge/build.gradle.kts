plugins {
    id("net.neoforged.moddev")
    id("platform")
}

platform {
    // bStats has no library for NeoForge.
    services("faststats")
}

// Minecraft runs on Java 21 from the oldest version the module supports, 1.21.1. It is compiled against
// that one; what it uses is the same in every later version, so one jar serves them all.
java.toolchain.languageVersion.set(JavaLanguageVersion.of(21))
tasks.withType<JavaCompile>().configureEach { options.release.set(21) }

neoForge {
    version = libs.versions.neoforge.get()
}

// FastStats' own NeoForge library is a mod with client screens and a jar per Minecraft version. A server
// needs neither, so the module brings FastStats' core and describes the server to it.
dependencies {
    api(project(":statistica-common"))

    "faststatsApi"(project(":statistica-integration:integration-faststats"))
    // The server provides Gson, at the version its Minecraft pins.
    "faststatsImplementation"(libs.faststats.config) { exclude(group = "com.google.code.gson") }
    "faststatsImplementation"(libs.faststats.core) { exclude(group = "com.google.code.gson") }
}
