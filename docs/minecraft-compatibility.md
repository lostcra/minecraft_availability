# Minecraft version compatibility

Active development targets Minecraft 26.3 and 1.16.5. Community maintainers can use the Java 8 port API to target other versions. [Community port guide](community-ports.md)

| Minecraft | Loader | Java | Status |
|---|---|---:|---|
| 1.16.5 | Fabric | 8 | Base Minecraft Availability mod |
| 1.16.5 | Forge | 8 | Base Minecraft Availability mod with optional Pixelmon add-on |
| 26.3 | Fabric | 25 | Base Minecraft Availability mod |

[Fabric development versions](https://fabricmc.net/develop/) · [Fabric Java requirements](https://wiki.fabricmc.net/tutorial:setup)

`SlotNavigation` calculates directional movement independently of Minecraft classes and compiles for Java 8. `SpeechTextProcessor` also compiles for Java 8. Keep these shared parts independent of loader APIs when adding older builds. Input handling, inventory interactions, speech output, and screen hooks use the loader and game APIs for each target.

## Choose a development build

Open a successful run on `codex/dev` and choose `minecraft-availability-26.3` or `minecraft-availability-1.16.5` for Fabric, or `minecraft-availability-forge-1.16.5` for Forge. Extract the base JAR into the matching profile's `mods` folder. [GitHub Actions builds](https://github.com/lostcra/minecraft_availability/actions/workflows/development-builds.yml?query=branch%3Acodex%2Fdev)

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

The standalone Forge base in `ports/forge-1.16.5` provides Minecraft menus, chat, text entry, inventory navigation, and speech settings. In the inventory, Tab and Shift+Tab select sections. Arrow keys move within the current section. Press Ctrl+Alt+S or use the Minecraft Availability button in the accessibility options to open the base settings.

The optional Pixelmon add-on in `addons/pixelmon-1.16.5` registers Pixelmon screens, item descriptions and the party inventory section with the Forge base. Install the Forge base, Pixelmon 9.1.13 and the add-on in the same profile. Open **Add-ons** in Minecraft Availability settings to download the approved Pixelmon add-on, or use the `minecraft-availability-pixelmon-1.16.5` build artifact. The installer places the JAR in that profile's `mods` folder. Restart Minecraft to load it. [Pixelmon controls (Russian)](../addons/pixelmon-1.16.5/README.md)

The JEI add-on targets Forge 1.16.5 and Fabric 26.3. Use the `minecraft-availability-jei-1.16.5` or `minecraft-availability-jei-26.3` build artifact for the matching profile, alongside JEI and Minecraft Availability 1.3.0-dev.1 or later. In **Add-ons**, enter the add-on JAR path. The installer stores the JAR in `mods/addon` and activates a copy in `mods` for the next launch. [JEI controls (Russian)](../README.RU.md)

The Add-ons tab also accepts a local JAR path or an HTTPS URL for the active loader. The 26.3 catalog is empty until an add-on is approved for that version.

## Verification for each port

Verify each port in its own game directory with the matching loader. Cover menu narration, chat, inventory arrows and Tab, anvil rename focus, text editing, and recipe navigation. Where a screen is unavailable in the target game version, check the equivalent interaction when one exists.
