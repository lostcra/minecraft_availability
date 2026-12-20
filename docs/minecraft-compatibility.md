# Minecraft version compatibility

The current build targets Minecraft 26.3. The other versions below need their own client integration and verification before their JARs can be distributed.

| Minecraft | Loader | Java | Status |
|---|---|---:|---|
| 1.12.2 | Forge | 8 | Port pending |
| 1.16.5 | Fabric | 8 | Port pending |
| 1.18.2 | Fabric | 17 | Port pending |
| 1.19.2 | Fabric | 17 | Port pending |
| 1.20.1 | Fabric | 17 | Port pending |
| 1.21.1 | Fabric | 21 | Port pending |
| 1.21.11 | Fabric | 21 | Port pending |
| 26.3 | Fabric | 25 | Supported |
| 26.4.1 | Fabric | 25 | Source incompatibilities identified |

[Forge for 1.12.2](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.12.2.html?lang=en) · [Fabric development versions](https://fabricmc.net/develop/) · [Fabric Java requirements](https://wiki.fabricmc.net/tutorial:setup)

`SlotNavigation` calculates directional movement independently of Minecraft classes and compiles for Java 8. `SpeechTextProcessor` also compiles for Java 8. Keep these shared parts independent of loader APIs when adding older builds. Input handling, inventory interactions, speech output, and screen hooks use the loader and game APIs for each target.

Compilation against Minecraft 26.4.1 and Fabric API 0.170.0 identified changes to widget visibility and rendering, recipe-book layout and overlays, sign editing, statistics tabs, and stonecutter recipes. The Minecraft version in `fabric.mod.json` reflects the supported client.

Verify each port in its own game directory with the matching loader. Cover menu narration, chat, inventory arrows and Tab, anvil rename focus, text editing, and recipe navigation. Where a screen is unavailable in the target game version, check the equivalent interaction when one exists.
