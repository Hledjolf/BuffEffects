// The Hytale plugin. The server jar is the API: compile-only, never bundled.
// The game-agnostic core is merged into the plugin jar, so server owners install a single file.
val hytaleServerJar = (findProperty("hytaleServerJar") as String?)
    ?: "${System.getenv("APPDATA")}/Hytale/install/release/package/game/latest/Server/HytaleServer.jar"

// CommandDeck's condition library, power and bonus APIs, compile-only: at run time they come from CommandDeck's own
// jar. BuffEffects requires 1.3.0 or later; the bonus API is there from 1.4.1.
val commandDeckJar = (findProperty("commandDeckJar") as String?)
    ?: "${System.getenv("APPDATA")}/Hytale/UserData/Mods/CommandDeck-1.4.1.jar"

dependencies {
    "implementation"(project(":core"))
    "compileOnly"(files(hytaleServerJar))
    "compileOnly"(files(commandDeckJar))
}

tasks.named<ProcessResources>("processResources") {
    inputs.property("version", rootProject.version.toString())
    filesMatching("manifest.json") { expand("version" to rootProject.version.toString()) }
}

tasks.named<Jar>("jar") {
    archiveBaseName.set("BuffEffects")
    destinationDirectory.set(rootProject.layout.buildDirectory.dir("mods"))
    from(project(":core").extensions.getByType<SourceSetContainer>()["main"].output)
    from(rootProject.file("LICENSE"))
}
