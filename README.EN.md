# Minecraft Availability

**Minecraft Availability** provides voiceover, keyboard navigation, and audio cues for blind and visually impaired Minecraft players. The main builds target **26.3** and **1.16.5** on Fabric. Community developers can use the shared port API. [Compatibility and builds](docs/minecraft-compatibility.md) · [Community port API](docs/community-ports.md)

The 26.3 and 1.16.5 development JARs are available as separate GitHub Actions artifacts. The feature description below refers to 26.3. [Choose a build](https://github.com/lostcra/minecraft_availability/actions/workflows/development-builds.yml?query=branch%3Acodex%2Fdev)

Minecraft 1.16.5 has a standalone Forge base mod. Pixelmon support installs alongside it as a separate add-on. [How 1.16.5 is organized](docs/minecraft-compatibility.md#minecraft-1165) · [Pixelmon installation and controls (Russian)](addons/pixelmon-1.16.5/README.md)

The **Just Enough Items (JEI)** accessibility add-on supports Forge 1.16.5 and Fabric 26.3. Install JEI in the same profile as Minecraft Availability. Open **Add-ons** in Minecraft Availability settings, select **Download JEI accessibility add-on**, and restart Minecraft.

- In the inventory, use `Tab` and `Shift+Tab` to reach JEI Items or JEI Bookmarks. Press `F` to search, `Enter` to apply the query, or `Escape` to cancel. An empty query clears the filter.
- Use the arrow keys to select items, `Page Up` and `Page Down` to change pages, and `Enter` to open a recipe. The keys configured in JEI for recipes, uses, and bookmarks work on the selected item.
- In the recipe screen, `Tab` and `Shift+Tab` change categories and announce workstations. `Page Up` and `Page Down` change pages. Up and down select a recipe. Left and right select an ingredient, the result, or the transfer button. `Home` repeats the selected ingredient, result, or transfer button. `Enter` activates the selection. `T` transfers the selected recipe into an open crafting grid if you have the ingredients. `Backspace` goes back.

It transforms Minecraft into a fully narrated and intuitive gaming environment supporting built-in and external speech synthesizers, character-by-character text field navigation, audio cues, and seamless keyboard controls.

---

## 🌟 Key Features

### 1. Global Fast-Toggle Hotkeys
* **`Ctrl + Alt + A`** — Global toggle for game and UI voiceover with spoken audio feedback.
* **`Ctrl + Alt + C`** — Independent toggle for in-game chat reading.
* **`Ctrl + Alt + S`** — Open the Accessibility Settings GUI.
* **`Ctrl + Alt + F`** (and **`F3`** key) — Announce coordinates, facing direction, biome, light level, targeted block/entity, and day.
* **`Control` key** (or **any key** when *Speech Interruption* is enabled) — **Instant speech silence/stop** (universal screen reader behavior like NVDA/JAWS: immediately silences ongoing speech).

---

### 2. Character-by-Character Navigation in Text Fields (`EditBox`)
Input fields in Minecraft now work just like accessible desktop text editors:
* **`Left` / `Right` Arrow keys**: Move the cursor with clear speech announcement for each character. Punctuation marks and path symbols (`\`, `/`, `:`, `.`, `-`, `_`, space) are spoken with human-readable names (*"backslash"*, *"colon"*, *"dot"*), preventing path input mistakes.
* **Line Boundaries**: Announces *"Start of line"* or *"End of line"*.
* **`Ctrl + Left` / `Ctrl + Right`**: Move by word with spoken word feedback.
* **`Up` / `Down` Arrow keys**: Announce the entire line.
* **`Home` / `End`**: Jump to the start or end of the line.
* **`Backspace` / `Delete`**: Announce the deleted character (*"Deleted: [char]"*).
* **Text Typing**: Instantly announces each typed character or symbol.
* Eliminates repetitive re-reading of the entire text box from the beginning on every cursor movement.

---

### 3. Voice Selection Menu (`VoiceSelectionScreen`)
The Voice button opens a dedicated voice picker menu:
* **Smart Sorting**: Active voice is listed first (marked with `✓`), Russian voices (`ru`, `russian`, `Aleksandr`, `Elena`, `Irina`) are placed at the very top, followed by English voices, then all other languages alphabetically.
* **Search Field**: Instantly filter available voices by name or language code (e.g. typing `ru`, `en`, `Irina`, `David`).
* **Pagination**: `<< Prev` and `Next >>` buttons for navigating large voice libraries (such as eSpeak's 80+ voices).
* **Test Voice**: A *"Test Voice"* button to sample any voice immediately.

---

### 4. Speech Synthesizers (TTS) & Smart Auto-Discovery
Supports three speech synthesizer backends:
1. **Windows SAPI (System)** — uses Windows system voices (Microsoft Irina, Zira, David, plus any installed SAPI 5 voices).
2. **Mojang Narrator** — Minecraft's built-in cross-platform narrator.
3. **Custom Synthesizers** (eSpeak, eSpeak NG, RHVoice, Piper, etc.):
   * **"Auto-Detect" Button**: Scans the Windows Registry (`HKLM/HKCU ... CurrentVersion\Uninstall`) and standard directories to find installed synthesizers in 1 click.
   * **Folder Support**: Point to a program folder (e.g. `C:\Program Files (x86)\eSpeak`); the mod automatically locates the executable inside subfolders.
   * **Installation Wizard**: Select an installer (`setup.exe`) and click *"Install..."*; the mod launches the installer, waits for completion, and automatically retrieves the newly registered install path from the Windows Registry.
   * **"Browse..." Button**: Opens standard Windows Explorer file chooser dialog.
   * **Installer Protection**: Blocks accidental execution of `setup.exe` as a TTS speaking process.

---

### 5. Advanced Speech Settings
* **Speech Interruption on Key Press**: Toggle instant silencing of ongoing speech whenever any key is pressed.
* **Punctuation Mode**:
  * *Off* — punctuation marks are skipped.
  * *Basic* — announces periods, commas, question marks, exclamation marks, and colons.
  * *All* — announces all special characters (brackets, slashes, hashes, asterisks, etc.).
* **Emoji Reading**: Automatically translates text emoticons (`:)`, `:D`, `XD`, `<3`, `¯\_(ツ)_/¯`) and Unicode emojis (😀, 😂, 🔥, ❤️, 👍) into descriptive words.
* **Capital Letters**:
  * *Off* — standard pitch without emphasis.
  * *Word* — speaks *"Capital [Letter]"*.
  * *Pitch* — raises voice pitch for capitals (native `-k 20` in eSpeak).
  * *Beep* — plays an audio click/beep on capital letters.
* **Speech Rate and Volume**: Smooth sliders from -10 to +10 and 0% to 100%.

---

### 6. Inventory & Menu Accessibility
* **Inventory**. Arrow keys follow the layout. `Up/Down` can also move between the container, inventory and hotbar. `Tab/Shift+Tab` switch groups and restore each group's last selected slot. Use `Space/Enter` to pick up or place items, `Shift+Space` for quick move and `R` to repeat the slot description. A border marks keyboard focus, which stays in place while the mouse is still.
* **Crafting tables and furnaces**. Tab moves through inventory, work slots, the recipe book and the hotbar in that order.
* **Creative inventory**. Tab and Shift+Tab switch between tabs, search and slot groups. Arrow keys select a category from the tab group. Page Up and Page Down scroll the catalog. Enter in search moves focus to the results.
  [Vanilla interface accessibility audit (Russian)](docs/vanilla-accessibility-audit.md)
* **What to read**. Settings let you independently control narration for screens, chat, inventory, item details, advancements, Minecraft tips, the F3 summary and shortcut feedback. Hands and equipment reads hotbar selections, offhand changes and newly equipped items. Settings also links to the player and add-on guides.
* **Advancements**. `Tab / Shift+Tab` switches tabs. Right and Left move to the child and parent, and Up and Down move between neighboring entries. `R` or `Ctrl+Alt+R` repeats the selected advancement's title, requirements and progress.
* **F3 Debug Menu**: Announces X Y Z coordinates, facing direction, biome, light level, targeted block/entity, and world day.

---

### 7. In-Game Chat Commands
* `/accessibility` or `/mcaccess` — Open accessibility settings menu.
* `/accessibility toggle` — Toggle voiceover on/off.
* `/accessibility chat` — Toggle chat narration on/off.
* `/accessibility rate <-10..10>` — Set speech rate.
* `/accessibility volume <0..100>` — Set speech volume.
* `/accessibility test` — Speak a test sentence.

---

## Workstations

In workstation menus, use `Tab` and `Shift+Tab` to move between groups, the arrow keys to navigate, `R` to repeat the focused entry, and `Enter` or Space to select it.

| Station | Available controls |
| --- | --- |
| Inventory crafting, crafting table, furnace, smoker, blast furnace | The recipe book reads the position, result and quantity, ingredient availability, and ingredients when detailed narration is enabled. Press `V` for recipe variants. Furnaces have a separate fuel slot. |
| Stonecutter | Uses the same narration order. Selecting a recipe fills the result slot. |
| Enchanting table | Press `Tab` to reach the options. The mod reads the enchantment clue, minimum experience level, and the level and lapis costs. It reads the applied enchantments after the server confirms the result. |
| Loom | Press `Tab` to reach banner patterns. Hear the pattern, color, and materials, select it, then take the banner from the result slot. |
| Smithing table, anvil, grindstone, cartography table, brewing stand, crafter | The mod reads each slot's role and contents. The anvil exposes its name field, the brewing stand reports time remaining, and the crafter reports cell state and its result preview. |
| Fletching table | The vanilla Minecraft 26.3 block has no crafting menu. Arrow recipes are available at the crafting table. |

## 💻 Developer Guide (Architecture & Building)

Minecraft Availability focuses on vanilla accessibility. Build a separate Fabric add-on to support the screens, items, and events of a specific mod. [Add-on developer guide](docs/addon-api.md)

[Supported Minecraft versions and port status](docs/minecraft-compatibility.md).

### Codebase Organization
Source code is located under `src/main/java/com/github/lostcra/mcaccessibility`:
* **`config/`**:
  * `AccessibilityConfig.java` — configuration model (saved to `.minecraft/config/minecraft_availability.json`).
  * `AccessibilitySettingsScreen.java` — main GUI settings screen.
  * `VoiceSelectionScreen.java` — voice browser with search and pagination.
  * `AddSynthesizerScreen.java` — external synthesizer setup screen.
  * `SynthesizerFinder.java` — registry query (`reg query`), folder scanner, and installer capture.
* **`mixin/`**:
  * `MixinKeyboardHandler.java` — hotkey handling and key press speech interruption.
  * `MixinScreen.java` — screen narration and suppression of redundant speech.
  * `MixinEditBox.java` — intercept text input, cursor movement, and deletion.
  * `MixinAbstractContainerScreen.java` — inventory slot narration and keyboard navigation.
  * `MixinAdvancementsScreen.java` — advancements tree navigation.
  * `MixinGameNarrator.java` — integration with Minecraft's narrator subsystem.
* **`navigation/`**:
  * `EditBoxNarrationHelper.java` — character-by-character, word, and line narration.
  * `InventoryNavigator.java` — inventory cursor and slot traversal logic.
  * `AdvancementNavigator.java` — advancement tree traversal logic.
  * `F3NarrationHelper.java` — F3 debug data extraction and formatting.
* **`tts/`**:
  * `SpeechEngine.java` — speech dispatcher and backend manager.
  * `SpeechTextProcessor.java` — emoji, emoticon, and punctuation translations.
  * `WindowsSapiBackend.java` — Windows SAPI through background PowerShell/System.Speech.
  * `CustomCommandBackend.java` — CLI synthesizers (eSpeak, RHVoice, Piper).
  * `MojangNarratorBackend.java` — fallback narrator backend.

### Building
The repository includes cross-platform build scripts with automatic discovery of Java 25 and `.minecraft` libraries:

Builds from `codex/dev` use a `-dev` version. The `v1.0.0` tag builds the stable release. Before installing a development build, move any other Minecraft Availability JAR out of `mods` so Fabric loads a single copy.

**On Windows (PowerShell):**
```powershell
# Build mod JAR (minecraft_availability-1.0.0.jar):
.\compile.ps1

# Build and copy directly into .minecraft/mods:
.\compile.ps1 -InstallToMods
```

**On Linux / macOS (Bash):**
```bash
# Build JAR file:
chmod +x ./compile.sh
./compile.sh

# Build and install to mods folder:
./compile.sh --install
```
