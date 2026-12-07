# Building BuffEffects

You need a JDK 25 and two jars to compile against (neither is bundled):

- **Hytale's server jar,** `HytaleServer.jar`. By default the build looks in the launcher's install folder: `%APPDATA%\Hytale\install\release\package\game\latest\Server\HytaleServer.jar`.
- **CommandDeck 1.4.1's jar,** for its condition library, power and bonus APIs. By default: `%APPDATA%\Hytale\UserData\Mods\CommandDeck-1.4.1.jar`.

Elsewhere? Pass their paths:

```
gradlew jar -PhytaleServerJar=<path to HytaleServer.jar> -PcommandDeckJar=<path to CommandDeck-1.4.1.jar>
```

The plugin is written to `build\mods\BuffEffects-1.1.0.jar`. Put it in your mods folder, with Mod Settings Manager and CommandDeck 1.3.0 or later.

`format\` documents the effect format for mod authors: start with `format\README.md`. `format\API.md` is the Java API, for mods that apply effects from code.
