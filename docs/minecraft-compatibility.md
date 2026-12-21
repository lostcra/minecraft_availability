# Minecraft version compatibility

Active development targets Minecraft 26.3 and 1.16.5. Community maintainers can use the Java 8 port API to target other versions. [Community port guide](community-ports.md)

| Minecraft | Loader | Java | Status |
|---|---|---:|---|
| 1.16.5 | Fabric | 8 | Base Minecraft Availability mod |
| 1.16.5 | Forge | 8 | Minecraft narration and Pixelmon support |
| 26.3 | Fabric | 25 | Base Minecraft Availability mod |

[Fabric development versions](https://fabricmc.net/develop/) · [Fabric Java requirements](https://wiki.fabricmc.net/tutorial:setup)

`SlotNavigation` calculates directional movement independently of Minecraft classes and compiles for Java 8. `SpeechTextProcessor` also compiles for Java 8. Keep these shared parts independent of loader APIs when adding older builds. Input handling, inventory interactions, speech output, and screen hooks use the loader and game APIs for each target.

## Choose a development build

Open a successful run on `codex/dev` and choose `minecraft-availability-26.3` or `minecraft-availability-1.16.5` for Fabric. For the Forge profile with Pixelmon, choose `minecraft-availability-pixelmon-1.16.5`. Extract the JAR into the matching profile's `mods` folder. [GitHub Actions builds](https://github.com/lostcra/minecraft_availability/actions/workflows/development-builds.yml?query=branch%3Acodex%2Fdev)

To run a single build from the development branch, pass `26.3`, `1.16.5`, or `1.16.5-pixelmon` to GitHub CLI. The web dropdown becomes available once the workflow is on the default branch. [GitHub workflow dispatch](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#workflow_dispatch)

```sh
gh workflow run development-builds.yml --ref codex/dev -f minecraft_version=1.16.5
```

Build from the repository root:

```sh
# Minecraft 26.3 with JDK 25 and Gradle 9.2.1
gradle build

# Minecraft 1.16.5 with JDK 17 and Gradle 8.14.3
gradle -p ports/fabric-legacy build
```

### Minecraft 1.16.5

The base Fabric mod uses Java 8 in-game and Fabric Loader 0.18.4 or newer. It includes configurable narration, SAPI and command-line synthesizers, focus and screen readout, text editing feedback, hands and equipment announcements, the F3 summary, inventory details, and the Fabric add-on API. Use Ctrl+Alt+S for settings and Ctrl+Alt+R to read the current screen. On a crafting or furnace screen, tap Shift to enter the recipe book, use arrows to select a recipe, V for variants, Enter to place it, and Tab to return to the inventory. In advancements, use Tab to change categories, arrows to explore, and R to read the selection.

Workstation-specific choice lists, full creative navigation, statistics navigation, and some GUI and text editor features from the 26.3 build are still outside the 1.16.5 feature set.

Pixelmon 9.1.13 runs in a separate Forge profile. The Forge JAR in `addons/pixelmon-1.16.5` currently bundles narration of regular Minecraft menus, chat, input, and inventory with Pixelmon-specific navigation and speech. It uses Minecraft's system narrator and shares the source for directional navigation and speech text processing with the base mod. The Fabric add-on API belongs to the Fabric builds.

The planned Forge layout has two JARs in the same profile. A base Minecraft Availability mod will provide general navigation and speech, and a separate Pixelmon add-on will use that base for Pixelmon screens. This layout requires a standalone Forge base with a client add-on interface. [Current Pixelmon build and controls (Russian)](../addons/pixelmon-1.16.5/README.md)

## Verification for each port

Verify each port in its own game directory with the matching loader. Cover menu narration, chat, inventory arrows and Tab, anvil rename focus, text editing, and recipe navigation. Where a screen is unavailable in the target game version, check the equivalent interaction when one exists.
