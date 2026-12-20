# Minecraft version compatibility

Active development targets Minecraft 26.3 and 1.16.5. Each version has its own JAR. Community maintainers can use the retained ports or start with the Java 8 port API. [Community port guide](community-ports.md)

| Minecraft | Loader | Java | Status |
|---|---|---:|---|
| 1.12.2 | Forge | 8 | Archived port |
| 1.16.5 | Fabric | 8 | Active development |
| 1.18.2 | Fabric | 17 | Archived port |
| 1.21.11 | Fabric | 21 | Archived port |
| 26.3 | Fabric | 25 | Active development |

[Forge for 1.12.2](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.12.2.html?lang=en) · [Fabric development versions](https://fabricmc.net/develop/) · [Fabric Java requirements](https://wiki.fabricmc.net/tutorial:setup)

`SlotNavigation` calculates directional movement independently of Minecraft classes and compiles for Java 8. `SpeechTextProcessor` also compiles for Java 8. Keep these shared parts independent of loader APIs when adding older builds. Input handling, inventory interactions, speech output, and screen hooks use the loader and game APIs for each target.

## Choose a development build

Open a successful run on `codex/dev` and choose the artifact named `minecraft-availability-26.3` or `minecraft-availability-1.16.5`. Extract the JAR into the matching profile's `mods` folder. [GitHub Actions builds](https://github.com/lostcra/minecraft_availability/actions/workflows/development-builds.yml?query=branch%3Acodex%2Fdev)

To run a single build from the development branch, pass `26.3` or `1.16.5` to GitHub CLI. The web dropdown becomes available once the workflow is on the default branch. [GitHub workflow dispatch](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#workflow_dispatch)

```sh
gh workflow run development-builds.yml --ref codex/dev -f minecraft_version=1.16.5
```

Build from the repository root:

```sh
# Minecraft 26.3 with JDK 25 and Gradle 9.2.1
gradle build

# Minecraft 1.16.5 with JDK 17 and Gradle 8.14.3
gradle -p ports/fabric-legacy -PminecraftVersion=1.16.5 build
```

### Minecraft 1.16.5

The port uses Java 8 in-game and Fabric Loader 0.18.4 or newer. It includes configurable narration, SAPI and command-line synthesizers, focus and screen readout, text editing feedback, hands and equipment announcements, the F3 summary, inventory details, and the Fabric add-on API. Use Ctrl+Alt+S for settings and Ctrl+Alt+R to read the current screen. On a crafting or furnace screen, tap Shift to enter the recipe book, use arrows to select a recipe, V for variants, Enter to place it, and Tab to return to the inventory. In advancements, use Tab to change categories, arrows to explore, and R to read the selection.

Workstation-specific choice lists, full creative navigation, statistics navigation, and some GUI and text editor features from the 26.3 build are still outside the 1.16.5 feature set.

## Archived ports

The 1.12.2, 1.18.2, and 1.21.11 ports remain in the repository. They include basic narration and slot navigation. The last builds of these ports are reproducible from commit `b4a874c`.

```sh
# Minecraft 1.12.2 with JDK 8 and Gradle 4.9
gradle -p ports/forge-1.12.2 build

# Minecraft 1.18.2 with JDK 17 and Gradle 8.14.3
gradle -p ports/fabric-legacy -PminecraftVersion=1.18.2 build

# Minecraft 1.21.11 with JDK 21 and Gradle 9.2.1
gradle -p ports/fabric-1.21.11 build
```

## Verification for each port

Verify each port in its own game directory with the matching loader. Cover menu narration, chat, inventory arrows and Tab, anvil rename focus, text editing, and recipe navigation. Where a screen is unavailable in the target game version, check the equivalent interaction when one exists.
