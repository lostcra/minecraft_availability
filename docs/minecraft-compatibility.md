# Minecraft version compatibility

The main build targets Minecraft 26.3. Minecraft 1.16.5 and 1.18.2 share an experimental port with a smaller feature set and a separate JAR for each game version.

| Minecraft | Loader | Java | Status |
|---|---|---:|---|
| 1.12.2 | Forge | 8 | Port pending |
| 1.16.5 | Fabric | 8 | Experimental build |
| 1.18.2 | Fabric | 17 | Experimental build |
| 1.19.2 | Fabric | 17 | Port pending |
| 1.20.1 | Fabric | 17 | Port pending |
| 1.21.1 | Fabric | 21 | Port pending |
| 1.21.11 | Fabric | 21 | Port pending |
| 26.3 | Fabric | 25 | Supported |
| 26.4.1 | Fabric | 25 | Source incompatibilities identified |

[Forge for 1.12.2](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.12.2.html?lang=en) · [Fabric development versions](https://fabricmc.net/develop/) · [Fabric Java requirements](https://wiki.fabricmc.net/tutorial:setup)

`SlotNavigation` calculates directional movement independently of Minecraft classes and compiles for Java 8. `SpeechTextProcessor` also compiles for Java 8. Keep these shared parts independent of loader APIs when adding older builds. Input handling, inventory interactions, speech output, and screen hooks use the loader and game APIs for each target.

Compilation against Minecraft 26.4.1 and Fabric API 0.170.0 identified changes to widget visibility and rendering, recipe-book layout and overlays, sign editing, statistics tabs, and stonecutter recipes. The Minecraft version in `fabric.mod.json` reflects the supported client.

## Experimental Fabric builds for Minecraft 1.16.5 and 1.18.2

The port implements screen-title and chat announcements, slot narration and interaction, and Tab navigation in the anvil. Tab switches slot groups, Shift+Tab goes back, the arrow keys move between slots, and Enter or Space interacts with the selected slot. Ctrl+Alt+A toggles narration and Ctrl+Alt+C toggles chat announcements.

Build from the repository root with JDK 17 and Gradle 8.12 or newer in the 8.x series. Each command produces a JAR named `minecraft_availability-<minecraft-version>-<mod-version>.jar` under `ports/fabric-legacy/build/<minecraft-version>/libs`.

```sh
gradle -p ports/fabric-legacy -PminecraftVersion=1.16.5 build
gradle -p ports/fabric-legacy -PminecraftVersion=1.18.2 build
```

Use a game directory for each Minecraft version with Fabric Loader 0.18.4 or newer. Run Minecraft 1.16.5 on Java 8 and Minecraft 1.18.2 on Java 17. Put only the JAR that matches the game's version in that profile's `mods` directory.

## Verification for each port

Verify each port in its own game directory with the matching loader. Cover menu narration, chat, inventory arrows and Tab, anvil rename focus, text editing, and recipe navigation. Where a screen is unavailable in the target game version, check the equivalent interaction when one exists.
