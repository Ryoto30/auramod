# Aura Mod (Fabric, Minecraft 1.21.11, client side)

Build: install JDK 21, then in this folder run `./gradlew build` (Windows: `gradlew build`).
The jar is `build/libs/auramod-1.0.0.jar`. Put it in your mods folder with Fabric Loader and Fabric API for 1.21.11.

Menu key: Right Shift by default (rebind in Options > Controls > Aura Mod).

If Gradle says a version is missing, get the current values from https://fabricmc.net/develop
and update `gradle.properties` (yarn_mappings, loader_version, loom_version, fabric_api_version).

Settings are saved to `config/auramod.json`.
