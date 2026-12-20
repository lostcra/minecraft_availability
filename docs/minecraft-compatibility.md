# Minecraft version compatibility

The main build targets Minecraft 26.3. Experimental builds for Minecraft 1.12.2, 1.16.5, 1.18.2, and 1.21.11 provide a smaller feature set. Each game version has its own JAR.

| Minecraft | Loader | Java | Status |
|---|---|---:|---|
| 1.12.2 | Forge | 8 | Experimental build |
| 1.16.5 | Fabric | 8 | Experimental build |
| 1.18.2 | Fabric | 17 | Experimental build |
| 1.19.2 | Fabric | 17 | Port pending |
| 1.20.1 | Fabric | 17 | Port pending |
| 1.21.1 | Fabric | 21 | Port pending |
| 1.21.11 | Fabric | 21 | Experimental build |
| 26.3 | Fabric | 25 | Supported |
| 26.4.1 | Fabric | 25 | Source incompatibilities identified |

[Forge for 1.12.2](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.12.2.html?lang=en) · [Fabric development versions](https://fabricmc.net/develop/) · [Fabric Java requirements](https://wiki.fabricmc.net/tutorial:setup)

`SlotNavigation` calculates directional movement independently of Minecraft classes and compiles for Java 8. `SpeechTextProcessor` also compiles for Java 8. Keep these shared parts independent of loader APIs when adding older builds. Input handling, inventory interactions, speech output, and screen hooks use the loader and game APIs for each target.

Compilation against Minecraft 26.4.1 and Fabric API 0.170.0 identified changes to widget visibility and rendering, recipe-book layout and overlays, sign editing, statistics tabs, and stonecutter recipes. The Minecraft version in `fabric.mod.json` reflects the supported client.

## Experimental builds

The ports implement screen-title and chat announcements, slot narration and interaction, and Tab navigation in the anvil. In 1.12.2, screen titles are announced on the main menu and the options screen. Tab switches slot groups, Shift+Tab goes back, the arrow keys move between slots, and Enter or Space interacts with the selected slot. Ctrl+Alt+A toggles narration and Ctrl+Alt+C toggles chat announcements.

Use a game directory for each Minecraft version and put the matching JAR in that profile's `mods` directory. The Forge build uses Forge 14.23.5.2860. The Fabric builds use Fabric Loader 0.18.4 or newer.

Build from the repository root. Each command produces a JAR named `minecraft_availability-<minecraft-version>-<mod-version>.jar`. The two shared Fabric builds write to `ports/fabric-legacy/build/<minecraft-version>/libs`. The other builds write to their port's `build/libs` folder.

```sh
# Minecraft 1.12.2 with JDK 8 and Gradle 4.9
gradle -p ports/forge-1.12.2 build

# Minecraft 1.16.5 and 1.18.2 with JDK 17 and Gradle 8.12 or newer in the 8.x series
gradle -p ports/fabric-legacy -PminecraftVersion=1.16.5 build
gradle -p ports/fabric-legacy -PminecraftVersion=1.18.2 build

# Minecraft 1.21.11 with JDK 21 and Gradle 9.2.1
gradle -p ports/fabric-1.21.11 build
```

## Verification for each port

Verify each port in its own game directory with the matching loader. Cover menu narration, chat, inventory arrows and Tab, anvil rename focus, text editing, and recipe navigation. Where a screen is unavailable in the target game version, check the equivalent interaction when one exists.
