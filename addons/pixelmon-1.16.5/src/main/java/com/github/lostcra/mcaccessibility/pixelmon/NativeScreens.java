package com.github.lostcra.mcaccessibility.pixelmon;

import com.github.lostcra.mcaccessibility.navigation.SlotNavigation;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.battles.BattleMode;
import com.pixelmonmod.pixelmon.api.battles.attack.AttackRegistry;
import com.pixelmonmod.pixelmon.api.pokemon.ribbon.Ribbon;
import com.pixelmonmod.pixelmon.api.pokemon.species.moves.Moves;
import com.pixelmonmod.pixelmon.battles.attacks.ImmutableAttack;
import com.pixelmonmod.pixelmon.battles.attacks.Attack;
import com.pixelmonmod.pixelmon.battles.attacks.ZMove;
import com.pixelmonmod.pixelmon.client.ClientProxy;
import com.pixelmonmod.pixelmon.api.dialogue.Dialogue;
import com.pixelmonmod.pixelmon.client.gui.custom.dialogue.DialogueScreen;
import com.pixelmonmod.pixelmon.client.gui.ItemDropsScreen;
import com.pixelmonmod.pixelmon.api.storage.PokemonStorage;
import com.pixelmonmod.pixelmon.api.storage.StoragePosition;
import com.pixelmonmod.pixelmon.client.gui.battles.AttackData;
import com.pixelmonmod.pixelmon.client.gui.battles.BattleScreen;
import com.pixelmonmod.pixelmon.client.gui.battles.ClientBattleManager;
import com.pixelmonmod.pixelmon.client.gui.battles.PixelmonClientData;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.BattleBaseScreen;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.BattleLogElement;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.BattleMenuElement;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.BattleMenuScreen;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.BattleScreen.ActionButton;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.ChooseAttack;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.MenuReuseElement;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.PokemonMenuButton;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.screens.ChooseTargets;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.screens.bag.ApplyToPokemon;
import com.pixelmonmod.pixelmon.client.gui.battles.battleScreens.screens.bag.ItemMenuButton;
import com.pixelmonmod.pixelmon.client.gui.battles.pokemonOverlays.AllyElement;
import com.pixelmonmod.pixelmon.client.gui.battles.pokemonOverlays.OpponentElement;
import com.pixelmonmod.pixelmon.client.gui.battles.pokemonOverlays.OverlayNew;
import com.pixelmonmod.pixelmon.items.ReviveItem;
import com.pixelmonmod.pixelmon.enums.technicalmoves.ITechnicalMove;
import com.pixelmonmod.pixelmon.client.gui.npc.AbstractShopScreen;
import com.pixelmonmod.pixelmon.client.gui.pc.PCScreen;
import com.pixelmonmod.pixelmon.api.storage.PCStorage;
import com.pixelmonmod.pixelmon.client.storage.ClientStorageManager;
import com.pixelmonmod.pixelmon.client.gui.pc.PokemonScreen;
import com.pixelmonmod.pixelmon.client.gui.pokechecker.PokeCheckerScreen;
import com.pixelmonmod.pixelmon.client.gui.pokechecker.PokeCheckerMovesScreen;
import com.pixelmonmod.pixelmon.client.gui.pokechecker.PokeCheckerStatsScreen;
import com.pixelmonmod.pixelmon.client.gui.pokechecker.PokeCheckerTMsScreen;
import com.pixelmonmod.pixelmon.client.gui.pokechecker.PokeCheckerTabsScreen;
import com.pixelmonmod.pixelmon.client.gui.pokechecker.ribbon.PokeCheckerRibbonsScreen;
import com.pixelmonmod.pixelmon.client.gui.pokechecker.ribbon.RibbonButton;
import com.pixelmonmod.pixelmon.client.gui.raids.RaidButton;
import com.pixelmonmod.pixelmon.client.gui.raids.RaidStartScreen;
import com.pixelmonmod.pixelmon.client.gui.starter.ChooseStarterScreen;
import com.pixelmonmod.pixelmon.client.gui.starter.StarterButton;
import com.pixelmonmod.pixelmon.client.gui.starter.StarterScreenPhase;
import com.pixelmonmod.pixelmon.client.gui.widgets.SWSHButton;
import com.pixelmonmod.pixelmon.client.gui.widgets.ImageButton;
import com.pixelmonmod.pixelmon.client.gui.widgets.PixelmonWidget;
import com.pixelmonmod.pixelmon.config.starter.Starter;
import com.pixelmonmod.pixelmon.config.starter.StarterList;
import com.pixelmonmod.pixelmon.battles.raids.RaidData;
import com.pixelmonmod.pixelmon.comm.packetHandlers.itemDrops.ItemDropMode;
import com.pixelmonmod.pixelmon.comm.packetHandlers.itemDrops.ItemDropPacket;
import com.pixelmonmod.pixelmon.entities.pixelmon.drops.DroppedItem;
import com.pixelmonmod.pixelmon.client.gui.pokedex.PokedexScreen;
import com.pixelmonmod.pixelmon.client.gui.vendingmachine.VendingMachineScreen;
import com.pixelmonmod.pixelmon.client.gui.selectMove.SelectMoveScreen;
import com.pixelmonmod.tcg.api.card.ImmutableCard;
import com.pixelmonmod.tcg.client.gui.CardScreen;
import com.pixelmonmod.tcg.client.gui.PackScreen;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.IGuiEventListener;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.glfw.GLFW;

final class NativeScreens {
    private static final int PC_BOX_SLOTS = 30;
    private static final int PC_PARTY_SLOTS = 6;

    private Screen screen;
    private MoveLists moveLists;
    private TextFieldWidget editing;
    private String previousText;
    private Target selection;
    private List<String> battleLog = Collections.emptyList();
    private BattleLogElement logOwner;
    private String pcInput;
    private TextFieldWidget pcField;
    private BattleMode battleMode;
    private String moveReplacementPrompt;
    private static String dialogueText(Dialogue dialogue) {
        List<String> lines = new ArrayList<>();
        if (dialogue.name != null && !dialogue.name.isEmpty()) lines.add(NpcRussian.translate(dialogue.name));
        lines.add(NpcRussian.translate(dialogue.getText()));
        dialogue.choices.forEach(choice -> lines.add(NpcRussian.translate(choice.text)));
        return String.join(". ", lines);
    }

    private String battleStatus;
    private long battleStatusChecked;
    private final ShopNavigation shop = new ShopNavigation();
    private String shopDialogue;
    private Dialogue npcDialogue;

    static boolean supports(Screen screen) {
        return screen != null && screen.getClass().getName().startsWith("com.pixelmonmod.");
    }

    void update(Screen next) {
        if (next != screen) {
            screen = next;
            moveLists = MoveLists.supports(next) ? new MoveLists() : null;
            editing = null;
            selection = null;
            battleLog = Collections.emptyList();
            logOwner = null;
            pcInput = null;
            pcField = null;
            battleMode = null;
            moveReplacementPrompt = null;
            battleStatus = null;
            battleStatusChecked = 0;
            shop.reset();
            shopDialogue = null;
            npcDialogue = null;
            if (next instanceof PokeCheckerScreen) {
                PixelmonText.say(cardPage((PokeCheckerScreen) next), true);
            } else if (next instanceof ItemDropsScreen) {
                PixelmonText.say(lootSummary((ItemDropsScreen) next), true);
            } else if (next instanceof PCScreen) {
                PixelmonText.say(pcHeading((PCScreen) next) + ". " + PixelmonText.tr("pc.help"), true);
            } else if (moveLists != null) {
                PixelmonText.say(title(next) + ". " + PixelmonText.tr("moves.help"), true);
            } else if (next instanceof PokedexScreen) {
                PixelmonText.say(PixelmonText.tr("dex.help") + ". " + DexNavigation.read((PokedexScreen) next, false), true);
            } else if (next instanceof VendingMachineScreen) {
                PixelmonText.say(title(next) + ". " + shop.summary((AbstractShopScreen) next), true);
            } else if (supports(next)) {
                PixelmonText.say(next instanceof BattleScreen
                        ? title(next) + ". " + PixelmonText.tr("battle.health.help") : title(next), true);
            }
        }
        if (supports(screen) && !(screen instanceof PCScreen)) {
            TextFieldWidget field = screen.getFocused() instanceof TextFieldWidget ? (TextFieldWidget) screen.getFocused() : null;
            if (field != null && field.isFocused() && (field != editing || !field.getValue().equals(previousText))) {
                previousText = field.getValue();
                PixelmonText.say(fieldLabel(field), true);
            }
            editing = field;
        }
        if (screen instanceof DialogueScreen) {
            Dialogue dialogue = get(Fields.NPC_DIALOGUE, screen);
            if (dialogue != null && dialogue != npcDialogue && PixelmonText.enabled()) {
                PixelmonText.say(dialogueText(dialogue), true);
            }
            npcDialogue = dialogue;
        }
        if (screen instanceof AbstractShopScreen) {
            NpcRussian.translateShop();
            String dialogue = shop.dialogue((AbstractShopScreen) screen);
            if (dialogue != null && !dialogue.isEmpty() && !dialogue.equals(shopDialogue)) PixelmonText.say(dialogue, false);
            shopDialogue = dialogue;
        }
        if (screen instanceof PCScreen && PixelmonText.enabled()) readPcInput((PCScreen) screen);
        if (!(screen instanceof BattleScreen) || !PixelmonText.enabled()) return;
        BattleScreen battle = (BattleScreen) screen;
        readBattleLog(battle);
        BattleMode mode = battle.bm == null ? null : battle.bm.getMode();
        if (isMoveReplacement(mode)) {
            String prompt = moveReplacementPrompt(battle.bm);
            if (mode != battleMode || !Objects.equals(prompt, moveReplacementPrompt)) {
                selection = null;
                PixelmonText.say(prompt, true);
            }
            battleMode = mode;
            moveReplacementPrompt = prompt;
            return;
        }
        long now = System.nanoTime();
        if (mode != battleMode) {
            battleMode = mode;
            selection = null;
            battleStatus = battleStatus(battle);
            battleStatusChecked = now;
            String state = mode == BattleMode.CHOOSE_TARGETS ? PixelmonText.tr("battle.choose_target")
                    : mode == BattleMode.APPLY_TO_POKEMON && battle.bm.itemToUse != null
                            ? PixelmonText.tr("battle.choose_recipient", PixelmonText.item(battle.bm.itemToUse.getItemStack())) : "";
            PixelmonText.say(state.isEmpty() ? battleStatus : state + ". " + battleStatus, false);
        } else if (now - battleStatusChecked >= 1_000_000_000L) {
            battleStatusChecked = now;
            String status = battleStatus(battle);
            if (!status.equals(battleStatus)) PixelmonText.say(status, false);
            battleStatus = status;
        }
    }

    private void readBattleLog(BattleScreen battle) {
        BattleLogElement owner = battle.battleLog;
        if (owner == null) return;
        if (owner != logOwner) {
            logOwner = owner;
            battleLog = Collections.emptyList();
        }
        List<String> latest = new ArrayList<>(list(Fields.BATTLE_LOG, owner));
        int added = latest.size();
        // Pixelmon prepends log entries and drops the oldest ones after 100 lines.
        // Match retained entries by identity so repeated combat lines still get read.
        for (int i = 0; i < latest.size() && !battleLog.isEmpty(); i++) {
            int overlap = latest.size() - i;
            if (overlap > battleLog.size()) continue;
            boolean retained = true;
            for (int j = 0; j < overlap; j++) {
                if (latest.get(i + j) != battleLog.get(j)) {
                    retained = false;
                    break;
                }
            }
            if (retained) {
                added = i;
                break;
            }
        }
        if (added == 0) {
            battleLog = latest;
            return;
        }
        List<String> spoken = new ArrayList<>(latest.subList(0, added));
        Collections.reverse(spoken);
        battleLog = latest;
        PixelmonText.say(battleLogText(spoken), false);
    }

    private static String battleLogText(List<String> lines) {
        StringBuilder text = new StringBuilder();
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;
            if (text.length() > 0) {
                char last = text.charAt(text.length() - 1);
                text.append(last == '.' || last == '!' || last == '?' ? " " : ". ");
            }
            text.append(line);
        }
        return text.toString();
    }

    private void readPcInput(PCScreen current) {
        TextFieldWidget search = get(Fields.PC_SEARCH, current);
        TextFieldWidget rename = get(Fields.PC_RENAME, current);
        TextFieldWidget field = search != null && search.isFocused() ? search
                : rename != null && rename.isFocused() ? rename : null;
        if (field == null && pcField != null) {
            selection = null;
            PixelmonText.say(pcHeading(current), true);
        } else if (field != null && (field != pcField || !Objects.equals(pcInput, field.getValue()))) {
            pcInput = field.getValue();
            String label = PixelmonText.tr(field == search ? "pc.search" : "pc.rename");
            PixelmonText.say(label + (pcInput.isEmpty() ? "" : ". " + pcInput), true);
        }
        pcField = field;
    }

    boolean key(Screen current, int key, int modifiers) {
        if (!PixelmonText.enabled() || !supports(current)) return false;
        if (screen != current) update(current);
        int command = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
        if ((modifiers & command) == command && key == GLFW.GLFW_KEY_R) {
            PixelmonText.say(summary(), true);
            return true;
        }
        if (current instanceof PCScreen) {
            PCScreen pc = (PCScreen) current;
            if (focusedField(Fields.PC_SEARCH, current) || focusedField(Fields.PC_RENAME, current)) {
                if (key == GLFW.GLFW_KEY_KP_ENTER) {
                    pc.keyPressed(GLFW.GLFW_KEY_ENTER, 0, modifiers);
                    return true;
                }
                return false;
            }
            if (current.getFocused() instanceof TextFieldWidget) current.setFocused(null);
            if ((modifiers & command) == 0 && pcKey(pc, key, modifiers)) return true;
        }
        if (current.getFocused() instanceof TextFieldWidget) {
            if (key != GLFW.GLFW_KEY_TAB) return false;
            ((TextFieldWidget) current.getFocused()).setFocus(false);
            current.setFocused(null);
        }
        if (moveLists != null && (modifiers & command) == 0 && moveLists.key(current, key)) {
            selection = null;
            return true;
        }
        if (current instanceof PokedexScreen && (modifiers & command) == 0
                && DexNavigation.key((PokedexScreen) current, key)) {
            selection = null;
            return true;
        }
        if (current instanceof DialogueScreen && (modifiers & command) == 0) {
            if (key == GLFW.GLFW_KEY_R && npcDialogue != null) {
                PixelmonText.say(dialogueText(npcDialogue), true);
                return true;
            }
            if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)
                    && npcDialogue != null && npcDialogue.choices.isEmpty()) {
                ((DialogueScreen) current).next();
                return true;
            }
        }
        if (current instanceof AbstractShopScreen && (modifiers & command) == 0) return shop.key((AbstractShopScreen) current, key);
        if (current instanceof BattleScreen && key == GLFW.GLFW_KEY_L && (modifiers & command) == 0) {
            readBattleLog((BattleScreen) current);
            List<String> history = new ArrayList<>(battleLog.subList(0, Math.min(8, battleLog.size())));
            Collections.reverse(history);
            PixelmonText.say(history.isEmpty() ? PixelmonText.tr("battle.log.empty") : battleLogText(history), true);
            return true;
        }
        if (current instanceof BattleScreen && key == GLFW.GLFW_KEY_H && (modifiers & command) == 0) {
            PixelmonText.say(readBattleHealth((BattleScreen) current), true);
            return true;
        }
        if (current instanceof PokeCheckerScreen && (modifiers & command) == 0) {
            PokeCheckerScreen card = (PokeCheckerScreen) current;
            if (key == GLFW.GLFW_KEY_R) {
                if (card instanceof PokeCheckerRibbonsScreen && selection != null) PixelmonText.say(selection.text, true);
                else PixelmonText.say(cardPage(card), true);
                return true;
            }
            if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_5) {
                openCardPage(card, key);
                return true;
            }
            if (card instanceof PokeCheckerTMsScreen && moveLearnable((PokeCheckerTMsScreen) card, key)) return true;
        }
        if (isStarterIntro(current) && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE)) {
            current.mouseClicked(current.width / 2.0, current.height / 2.0, 0);
            PixelmonText.say(summary(), true);
            return true;
        }
        if (key != GLFW.GLFW_KEY_TAB && key != GLFW.GLFW_KEY_LEFT && key != GLFW.GLFW_KEY_RIGHT
                && key != GLFW.GLFW_KEY_UP && key != GLFW.GLFW_KEY_DOWN && key != GLFW.GLFW_KEY_ENTER
                && key != GLFW.GLFW_KEY_KP_ENTER
                && key != GLFW.GLFW_KEY_SPACE && key != GLFW.GLFW_KEY_R
                && key != GLFW.GLFW_KEY_PAGE_UP && key != GLFW.GLFW_KEY_PAGE_DOWN) return false;
        List<Target> targets = targets(current);
        if (targets.isEmpty()) {
            if (current instanceof BattleScreen && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE)) {
                BattleScreen battle = (BattleScreen) current;
                if (battle.battleLog != null && battle.bm != null && battle.bm.hasMoreMessages()) {
                    battle.battleLog.acknowledge();
                    readBattleLog(battle);
                    return true;
                }
            }
            return false;
        }
        Target focused = currentTarget(targets);
        switch (key) {
            case GLFW.GLFW_KEY_TAB:
                int direction = (modifiers & GLFW.GLFW_MOD_SHIFT) == 0 ? 1 : -1;
                int index = focused == null ? (direction > 0 ? 0 : targets.size() - 1)
                        : Math.floorMod(targets.indexOf(focused) + direction, targets.size());
                focus(targets.get(index));
                return true;
            case GLFW.GLFW_KEY_LEFT: move(targets, focused, -1, 0); return true;
            case GLFW.GLFW_KEY_RIGHT: move(targets, focused, 1, 0); return true;
            case GLFW.GLFW_KEY_UP: move(targets, focused, 0, -1); return true;
            case GLFW.GLFW_KEY_DOWN: move(targets, focused, 0, 1); return true;
            case GLFW.GLFW_KEY_R:
                readTarget(current, focused == null ? targets.get(0) : focused);
                return true;
            case GLFW.GLFW_KEY_PAGE_UP:
            case GLFW.GLFW_KEY_PAGE_DOWN:
                String page = key == GLFW.GLFW_KEY_PAGE_UP ? "page.1" : "page.0";
                for (Target target : targets) {
                    if (target.id.equals(page)) {
                        activate(current, target);
                        return true;
                    }
                }
                return false;
            case GLFW.GLFW_KEY_ENTER:
            case GLFW.GLFW_KEY_KP_ENTER:
            case GLFW.GLFW_KEY_SPACE:
                if (focused == null) return false;
                if (current instanceof PCScreen && focused.id.startsWith("pc.slot.")) {
                    if (key == GLFW.GLFW_KEY_SPACE) readTarget(current, focused);
                    else pcMove((PCScreen) current, focused);
                } else {
                    activate(current, focused);
                }
                return true;
            default:
                return false;
        }
    }

    void draw(Screen current, MatrixStack pose) {
        if (current == screen && selection != null && PixelmonText.enabled()) {
            outline(pose, selection.x, selection.y, selection.width, selection.height);
        }
    }

    private void activate(Screen current, Target target) {
        if (!target.enabled) {
            PixelmonText.say(target.text, true);
            return;
        }
        ClientBattleManager battle = current instanceof BattleScreen ? ((BattleScreen) current).bm : null;
        Object previousMode = battle == null ? null : battle.getMode();
        Object previousBag = battle == null ? null : battle.bagSection;
        if (current instanceof ItemDropsScreen && target.id.startsWith("loot.item.")) {
            // This screen uses the last rendered hover index for item clicks, independently of click coordinates.
            int slot = Integer.parseInt(target.id.substring("loot.item.".length()));
            set(Fields.LOOT_HOVER, current, slot);
            current.mouseClicked(target.centerX(), (current.height - 182) / 2.0, 0);
        } else {
            current.mouseClicked(target.centerX(), target.centerY(), 0);
        }
        if (Minecraft.getInstance().screen != current) return;
        current.mouseReleased(target.centerX(), target.centerY(), 0);
        if (battle != null && previousMode != battle.getMode()) {
            selection = null;
            return;
        }
        if (battle != null && previousBag != battle.bagSection) {
            selection = null;
            PixelmonText.say(battle.bagSection == null ? PixelmonText.tr("battle.button.bag") : battle.bagSection.getLocalizedName(), true);
            return;
        }
        if (current instanceof PCScreen && target.id.startsWith("page.")) {
            selection = null;
            PixelmonText.say(pcHeading((PCScreen) current), true);
            return;
        }
        List<Target> next = targets(current);
        Target focused = currentTarget(next);
        selection = focused == null && !next.isEmpty() ? next.get(0) : focused;
        if (selection != null) PixelmonText.say(selection.text, true);
    }

    private static void openCardPage(PokeCheckerScreen card, int key) {
        PokemonStorage storage = get(Fields.SUMMARY_STORAGE, card);
        StoragePosition position = get(Fields.SUMMARY_POSITION, card);
        Screen parent = get(Fields.SUMMARY_PARENT, card);
        if (storage == null || position == null) return;
        Screen next;
        switch (key) {
            case GLFW.GLFW_KEY_2: next = new PokeCheckerMovesScreen(storage, position, parent); break;
            case GLFW.GLFW_KEY_3: next = new PokeCheckerStatsScreen(storage, position, parent); break;
            case GLFW.GLFW_KEY_4: next = new PokeCheckerTMsScreen(card); break;
            case GLFW.GLFW_KEY_5: next = new PokeCheckerRibbonsScreen(card); break;
            default: next = new PokeCheckerScreen(storage, position, parent); break;
        }
        Minecraft.getInstance().setScreen(next);
    }

    private static String cardPage(PokeCheckerScreen card) {
        Pokemon pokemon = get(Fields.SUMMARY_POKEMON, card);
        if (card instanceof PokeCheckerStatsScreen) return PixelmonText.pokemonStats(pokemon);
        if (card instanceof PokeCheckerMovesScreen) return PixelmonText.pokemonMoves(pokemon);
        if (card instanceof PokeCheckerTMsScreen) return learnable((PokeCheckerTMsScreen) card, pokemon) + ". " + PixelmonText.tr("party.card.learnable.help");
        if (card instanceof PokeCheckerRibbonsScreen) {
            if (pokemon == null || pokemon.getRibbons().isEmpty()) return PixelmonText.tr("party.card.ribbons.empty");
            return PixelmonText.tr("party.card.ribbons.count", pokemon.getRibbons().size());
        }
        return PixelmonText.pokemon(pokemon, true) + ". " + PixelmonText.tr("party.card.help");
    }

    private static boolean moveLearnable(PokeCheckerTMsScreen card, int key) {
        Pokemon pokemon = get(Fields.SUMMARY_POKEMON, card);
        if (pokemon == null || pokemon.isEgg()) return false;
        int category = get(Fields.TM_CATEGORY, card);
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            category = Math.floorMod(category + 1 + (key == GLFW.GLFW_KEY_LEFT ? -1 : 1), 11) - 1;
            set(Fields.TM_CATEGORY, card, category);
            set(Fields.TM_SELECTED, card, 0);
            set(Fields.TM_SCROLL, card, 0);
        } else if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            List<String> moves = learnableMoves(card, pokemon, category);
            if (!moves.isEmpty()) {
                int index = Math.floorMod((Integer) get(Fields.TM_SELECTED, card)
                        + (key == GLFW.GLFW_KEY_UP ? -1 : 1), moves.size());
                set(Fields.TM_SELECTED, card, index);
                set(Fields.TM_SCROLL, card, Math.max(0, index - 5));
            }
        } else return false;
        PixelmonText.say(learnable(card, pokemon), true);
        return true;
    }

    private static String learnable(PokeCheckerTMsScreen card, Pokemon pokemon) {
        if (pokemon == null || pokemon.isEgg()) return PixelmonText.tr("empty");
        int category = get(Fields.TM_CATEGORY, card);
        List<String> moves = learnableMoves(card, pokemon, category);
        String title = category == -1 ? PixelmonText.tr("party.card.learnable.level")
                : category == 0 ? PixelmonText.tr("party.card.learnable.egg") : PixelmonText.tr("party.card.learnable.tm", category);
        if (moves.isEmpty()) return title + ". " + PixelmonText.tr("pokemon.moves.empty");
        int index = Math.max(0, Math.min(moves.size() - 1, (Integer) get(Fields.TM_SELECTED, card)));
        return title + ". " + PixelmonText.tr("party.card.learnable.entry", index + 1, moves.size(), moves.get(index));
    }

    private static List<String> learnableMoves(PokeCheckerTMsScreen card, Pokemon pokemon, int category) {
        Moves moves = pokemon.getForm().getMoves();
        List<String> entries = new ArrayList<>();
        if (category == -1) {
            for (Pair<Integer, ImmutableAttack> move : moves.getFormatLevelMoves()) {
                entries.add(PixelmonText.tr("party.card.learnable.at_level", move.getLeft(), PixelmonText.learnableMove(move.getRight())));
            }
            return entries;
        }
        if (category == 0) {
            NativeScreens.<ImmutableAttack>list(Fields.TM_EGG_MOVES, card).stream().map(PixelmonText::learnableMove).forEach(entries::add);
        } else {
            moves.getGenerationMoves(category).stream().filter(Objects::nonNull)
                    .sorted(Comparator.comparingInt(ITechnicalMove::getId)).map(ITechnicalMove::getAttack)
                    .map(move -> move == null ? PixelmonText.tr("empty") : PixelmonText.learnableMove(move)).forEach(entries::add);
        }
        return entries;
    }

    private void move(List<Target> targets, Target focused, int x, int y) {
        if (focused == null) {
            focus(targets.get(0));
            return;
        }
        Target next = SlotNavigation.findNeighbor(targets, focused, x, y, true, Target::centerX, Target::centerY);
        focus(next == null ? focused : next);
    }

    private void focus(Target target) {
        selection = target;
        PixelmonText.say(target.text, true);
    }

    private void readTarget(Screen current, Target target) {
        if (current instanceof PCScreen && target.id.startsWith("pc.slot.")) {
            selection = target;
            Pokemon pokemon = ((PCScreen) current).getSlotAt(target.centerX(), target.centerY());
            PixelmonText.say(pokemon == null ? target.text : PixelmonText.pokemon(pokemon, true), true);
        } else {
            focus(target);
        }
    }

    private static boolean focusedField(Field field, Screen screen) {
        TextFieldWidget widget = get(field, screen);
        return widget != null && widget.isFocused();
    }

    private Target currentTarget(List<Target> targets) {
        if (selection != null) {
            for (Target target : targets) {
                if (selection.id.equals(target.id)) return target;
            }
        }
        return null;
    }

    private String summary() {
        if (isStarterIntro(screen)) return PixelmonText.tr("starter.intro");
        if (screen instanceof ItemDropsScreen) return lootSummary((ItemDropsScreen) screen);
        Set<String> lines = new LinkedHashSet<>();
        if (!(screen instanceof BattleScreen)) PixelmonText.add(lines, title(screen));
        if (screen instanceof BattleScreen) {
            BattleScreen battle = (BattleScreen) screen;
            if (battle.bm != null && isMoveReplacement(battle.bm.getMode())) {
                PixelmonText.add(lines, moveReplacementPrompt(battle.bm));
            } else {
                PixelmonText.add(lines, title(screen));
                if (battle.bm != null && battle.bm.getMode() == BattleMode.APPLY_TO_POKEMON && battle.bm.itemToUse != null) {
                    PixelmonText.add(lines, PixelmonText.tr("battle.choose_recipient", PixelmonText.item(battle.bm.itemToUse.getItemStack())));
                } else if (battle.bm != null && battle.bm.getMode() == BattleMode.CHOOSE_TARGETS) {
                    PixelmonText.add(lines, PixelmonText.tr("battle.choose_target"));
                }
                PixelmonText.add(lines, battleStatus(battle));
                if (battle.battleLog != null) PixelmonText.add(lines, get(Fields.BATTLE_MESSAGE, battle.battleLog));
            }
        } else if (screen instanceof PokeCheckerScreen) {
            PixelmonText.add(lines, cardPage((PokeCheckerScreen) screen));
        } else if (screen instanceof AbstractShopScreen) {
            PixelmonText.add(lines, shop.summary((AbstractShopScreen) screen));
        } else if (screen instanceof PCScreen) {
            PixelmonText.add(lines, pcHeading((PCScreen) screen));
        } else if (screen instanceof RaidStartScreen) {
            RaidData raid = get(Fields.RAID_DATA, screen);
            if (raid != null && raid.getSpecies() != null) {
                PixelmonText.add(lines, PixelmonText.tr("raid.details", raid.getSpecies().getNameTranslation().getString(),
                        raid.getStars(), raid.getPlayers().size()));
            }
        }
        List<Target> controls = targets(screen);
        Target selected = currentTarget(controls);
        if (selected == null && !(screen instanceof BattleScreen) && !(screen instanceof PCScreen)
                && !(screen instanceof PokeCheckerScreen) && !(screen instanceof AbstractShopScreen)) {
            for (Target target : controls) PixelmonText.add(lines, target.text);
        }
        if (selected != null) PixelmonText.add(lines, selected.text);
        return PixelmonText.sentences(lines);
    }

    private String battleStatus(BattleScreen screen) {
        ClientBattleManager battle = screen.bm;
        if (battle == null) return "";
        Set<String> lines = new LinkedHashSet<>();
        battleLine(lines, battle.displayedOurPokemon, "battle.ours", false);
        if (lines.isEmpty() && ClientStorageManager.party != null) {
            PixelmonClientData active = battle.getCurrentPokemon();
            if (active != null && active.species != null) {
                lines.add(PixelmonText.tr("battle.ours", PixelmonText.combatant(active, false)));
            }
        }
        battleLine(lines, battle.displayedAllyPokemon, "battle.ally", false);
        battleLine(lines, battle.displayedEnemyPokemon, "battle.opponent", true);
        return PixelmonText.sentences(lines);
    }

    private String readBattleHealth(BattleScreen battle) {
        String text = battleStatus(battle);
        return text.isEmpty() ? PixelmonText.tr("battle.health.wait") : text;
    }

    private void battleLine(Set<String> lines, PixelmonClientData[] team, String role, boolean opponent) {
        if (team == null) return;
        for (PixelmonClientData pokemon : team) {
            if (pokemon != null && pokemon.species != null) {
                lines.add(PixelmonText.tr(role, PixelmonText.combatant(pokemon, opponent)));
            }
        }
    }

    private static boolean isStarterIntro(Screen screen) {
        return screen instanceof ChooseStarterScreen && get(Fields.STARTER_PHASE, screen) == StarterScreenPhase.Copyright;
    }

    private static String title(Screen screen) {
        if (screen instanceof ChooseStarterScreen) {
            return PixelmonText.tr(isStarterIntro(screen) ? "starter.intro" : "starter.title");
        }
        if (screen instanceof BattleScreen) return PixelmonText.tr("battle.title");
        if (screen instanceof PokeCheckerScreen) return PixelmonText.tr("party.card");
        if (screen instanceof CardScreen) return CardText.read((CardScreen) screen);
        if (screen instanceof VendingMachineScreen) return PixelmonText.tr("screen.VendingMachineScreen");
        if (screen instanceof PokedexScreen) return DexNavigation.read((PokedexScreen) screen, true);
        if (screen instanceof AbstractShopScreen) return PixelmonText.tr("shop.title");
        if (screen instanceof PCScreen) return PixelmonText.tr("pc.title");
        if (screen instanceof RaidStartScreen) return PixelmonText.tr("raid.title");
        return screen == null ? "" : screenTitle(screen);
    }

    static String screenTitle(Screen screen) {
        String key = "mcaccessibility_pixelmon.screen." + screen.getClass().getSimpleName();
        String title = screen.getTitle().getString().trim();
        if (I18n.exists(key)) {
            String name = I18n.get(key);
            return title.isEmpty() || name.equalsIgnoreCase(title) ? name : name + ". " + title;
        }
        return title.isEmpty() ? screen.getClass().getSimpleName().replaceAll("([a-z])([A-Z])", "$1 $2") : title;
    }

    static String fieldLabel(TextFieldWidget field) {
        String label = field.getMessage().getString().trim();
        return (label.isEmpty() ? PixelmonText.tr("field") : label) + ". "
                + (field.getValue().isEmpty() ? PixelmonText.tr("empty") : field.getValue());
    }

    private List<Target> targets(Screen current) {
        List<Target> result = new ArrayList<>();
        if (current == null || isStarterIntro(current)) return result;
        if (current instanceof ItemDropsScreen) return lootTargets((ItemDropsScreen) current);
        if (current instanceof PackScreen) {
            List<ImmutableCard> cards = list(Fields.PACK_CARDS, current);
            List<Integer> viewed = list(Fields.PACK_VIEWED, current);
            // PackScreen checks two rows of 72 by 112 pixel hit areas, with five cards on top.
            for (int i = 0; i < cards.size(); i++) {
                int x = current.width / 2 - 36 + (i < 5 ? i * 75 - 150 : (i - 5) * 75 - 180);
                int y = current.height / 2 + (i < 5 ? -113 : 2);
                String label = viewed.contains(i) ? CardText.describe(cards.get(i)) : PixelmonText.tr("card.hidden");
                result.add(new Target("pack." + i, x, y, 72, 112, PixelmonText.tr("card.entry", i + 1, cards.size(), label)));
            }
        }
        if (current instanceof SelectMoveScreen) {
            Pokemon pokemon = get(Fields.SELECT_MOVE_POKEMON, current);
            if (pokemon != null) {
                for (int i = 0; i < pokemon.getMoveset().size(); i++) {
                    String move = PixelmonText.move(pokemon.getMoveset().get(i));
                    if (!move.isEmpty()) result.add(new Target("select.move." + i, current.width / 2 - 30,
                            current.height / 2 - 94 + i * 22, 150, 22, move));
                }
            }
        }
        if (current instanceof ChooseStarterScreen) {
            starterTargets((ChooseStarterScreen) current, result);
            return result;
        }
        if (current instanceof BattleScreen) {
            BattleScreen battle = (BattleScreen) current;
            BattleBaseScreen panel = get(Fields.BATTLE_PANEL, current);
            if (battle.bm != null && isMoveReplacement(battle.bm.getMode())) {
                if (panel != null && panel.getMode() == battle.bm.getMode()) moveReplacementTargets(battle, result);
                return result;
            }
            if (panel != null && battle.bm != null && panel.getMode() == battle.bm.getMode()) {
                Set<IGuiEventListener> controls = new LinkedHashSet<>(list(Fields.SCREEN_BUTTONS, panel));
                controls.addAll(panel.children());
                if (!(panel instanceof ChooseAttack)) controls.removeIf(control -> control instanceof ActionButton);
                widgetTargets(new ArrayList<>(controls), "battle.", result);
                if (panel instanceof ApplyToPokemon) {
                    BattleMenuElement<?> recipients = get(Fields.BATTLE_ITEM_RECIPIENTS, panel);
                    if (recipients != null) {
                        boolean revive = battle.bm.itemToUse != null && battle.bm.itemToUse.getItemStack().getItem() instanceof ReviveItem;
                        for (Object element : recipients.getPageButtons()) {
                            PokemonMenuButton button = (PokemonMenuButton) element;
                            PixelmonClientData pokemon = button.getPig();
                            if (!button.visible || pokemon == null || pokemon.species == null) continue;
                            boolean available = button.active && pokemon.health != null && (pokemon.health.get() <= 0) == revive;
                            String text = PixelmonText.combatant(pokemon, false);
                            if (!available) text = PixelmonText.tr("minecraft.unavailable", text);
                            result.add(new Target("battle.recipient." + pokemon.pokemonUUID, button.x, button.y,
                                    button.getWidth(), button.getHeight(), text, available));
                        }
                        battleMenuBack(recipients, result, "battle.back_bag", false);
                    }
                } else if (panel instanceof ChooseTargets) {
                    attackTargets(battle, result);
                } else if (panel instanceof BattleMenuScreen) {
                    BattleMenuElement<?> menu = get(Fields.BATTLE_MENU, panel);
                    if (menu != null) battleMenuTargets(menu, result);
                } else if (panel instanceof ChooseAttack) {
                    ChooseAttack.EvoButton button = get(Fields.BATTLE_EVOLUTION, panel);
                    if (button != null && button.visible && button.pressable && battle.bm != null) {
                        boolean enabled = battle.bm.megaEvolving || battle.bm.dynamaxing || battle.bm.showZMoves;
                        addWidget(result, "battle.evolution", button,
                                PixelmonText.tr(enabled ? "battle.evolution.on" : "battle.evolution.off"));
                    }
                }
            }
        } else if (current instanceof PCScreen) {
            pcTargets((PCScreen) current, result);
        } else if (current instanceof PokeCheckerRibbonsScreen) {
            int left = get(Fields.SUMMARY_LEFT, current);
            int top = get(Fields.SUMMARY_TOP, current);
            for (IGuiEventListener child : current.children()) {
                if (!(child instanceof ImageButton)) continue;
                ImageButton page = (ImageButton) child;
                if (page.y == top - 24 && page.getWidth() == 24 && page.active && page.visible) {
                    boolean previous = page.x == left + 62;
                    addWidget(result, previous ? "page.1" : "page.0", page,
                            PixelmonText.tr(previous ? "page.previous" : "page.next"));
                }
            }
        } else if (current instanceof RaidStartScreen) {
            List<RaidButton> buttons = list(Fields.RAID_BUTTONS, current);
            for (int i = 0; i < buttons.size(); i++) {
                RaidButton button = buttons.get(i);
                if (button.isInteractable()) {
                    addCustom(result, "raid." + i, button, Fields.RAID_BOUNDS, get(Fields.RAID_LABEL, button));
                }
            }
        }
        widgetTargets(current.children(), "screen.", result);
        return result;
    }

    private static String lootSummary(ItemDropsScreen screen) {
        List<String> lines = new ArrayList<>();
        lines.add(PixelmonText.tr("loot.title"));
        ItemDropPacket drops = get(Fields.LOOT_DROPS, screen);
        if (drops == null) return PixelmonText.sentences(lines);
        if (drops.hasCustomTitle && drops.customTitle != null) {
            lines.add(drops.customTitle.getString());
        } else if (drops.mode == ItemDropMode.NormalTrainer) {
            lines.add(I18n.get("gui.guiItemDrops.beatTrainer1"));
        } else if (drops.mode == ItemDropMode.Boss && ClientProxy.battleManager != null) {
            PixelmonClientData[] opponents = ClientProxy.battleManager.displayedEnemyPokemon;
            if (opponents != null && opponents.length > 0 && opponents[0] != null && opponents[0].species != null) {
                lines.add(I18n.get("gui.guiItemDrops.beatBossPixelmon1", opponents[0].species.getLocalizedName()));
            }
        }
        for (Target target : lootTargets(screen)) lines.add(target.text);
        lines.add(PixelmonText.tr("loot.help"));
        return PixelmonText.sentences(lines);
    }

    private static List<Target> lootTargets(ItemDropsScreen screen) {
        List<Target> result = new ArrayList<>();
        ItemDropPacket drops = get(Fields.LOOT_DROPS, screen);
        if (drops == null || drops.items == null) return result;
        int left = (screen.width - 280) / 2;
        int top = (screen.height - 182) / 2;
        for (int i = 0; i < drops.items.length; i++) {
            DroppedItem drop = drops.items[i];
            if (drop == null || drop.item == null || drop.item.isEmpty()) continue;
            result.add(new Target("loot.item." + i, left + 15 + i % 4 * 40, top + 45 + i / 4 * 30, 24, 24,
                    PixelmonText.item(drop.item), Fields.LOOT_HOVER != null));
        }
        result.add(new Target("loot.take_all", left + 180, top + 150, 90, 20, I18n.get("gui.guiItemDrops.takeAll")));
        result.add(new Target("loot.drop_all", left + 10, top + 150, 90, 20, I18n.get("gui.guiItemDrops.drop")));
        return result;
    }

    private static boolean isMoveReplacement(BattleMode mode) {
        return mode == BattleMode.REPLACE_ATTACK || mode == BattleMode.YES_NO_REPLACE_MOVE;
    }

    private static Pokemon learningPokemon(AttackData pending) {
        return ClientStorageManager.party == null ? null : ClientStorageManager.party.find(pending.pokemonUUID);
    }

    private static String moveReplacementPrompt(ClientBattleManager battle) {
        if (battle.newAttackList.isEmpty()) return "";
        AttackData pending = battle.newAttackList.get(0);
        Pokemon pokemon = learningPokemon(pending);
        if (pokemon == null || pending.attack.getMove() == null) return "";
        String newMove = pending.attack.getMove().getLocalizedName();
        if (battle.getMode() == BattleMode.REPLACE_ATTACK) {
            return PixelmonText.tr("learn_move.prompt", pokemon.getFormattedDisplayName().getString(), PixelmonText.move(pending.attack));
        }
        if (battle.selectedAttack == -1) return PixelmonText.tr("learn_move.confirm_skip", newMove);
        if (battle.selectedAttack < 0 || battle.selectedAttack >= pokemon.getMoveset().size()) return "";
        Attack old = pokemon.getMoveset().get(battle.selectedAttack);
        if (old == null || old.getMove() == null) return "";
        return PixelmonText.tr("learn_move.confirm_replace", old.getMove().getLocalizedName(), newMove);
    }

    private static void moveReplacementTargets(BattleScreen battle, List<Target> result) {
        if (battle.bm.newAttackList.isEmpty()) return;
        AttackData pending = battle.bm.newAttackList.get(0);
        Pokemon pokemon = learningPokemon(pending);
        if (pokemon == null || pending.attack.getMove() == null) return;
        // Pixelmon draws these controls directly and handles clicks relative to the center of the screen.
        int x = battle.width / 2;
        int y = battle.height / 2;
        if (battle.bm.getMode() == BattleMode.YES_NO_REPLACE_MOVE) {
            result.add(new Target("learn_move.no", x + 63, y + 5, 45, 26, PixelmonText.tr("learn_move.no")));
            result.add(new Target("learn_move.yes", x + 63, y - 33, 45, 26, PixelmonText.tr("learn_move.yes")));
            return;
        }
        for (int i = 0; i < pokemon.getMoveset().size(); i++) {
            String move = PixelmonText.move(pokemon.getMoveset().get(i));
            if (!move.isEmpty()) {
                result.add(new Target("learn_move.slot." + i, x - 30, y - 94 + 22 * i, 150, 22,
                        PixelmonText.tr("learn_move.replace", move)));
            }
        }
        result.add(new Target("learn_move.skip", x - 30, y + 3, 150, 22,
                PixelmonText.tr("learn_move.skip", pending.attack.getMove().getLocalizedName())));
    }

    private boolean pcKey(PCScreen current, int key, int modifiers) {
        if (key == GLFW.GLFW_KEY_F || key == GLFW.GLFW_KEY_F2) {
            int binding = (key == GLFW.GLFW_KEY_F ? ClientProxy.pcSearchKeyBind : ClientProxy.pcRenameKeyBind).getKey().getValue();
            current.keyPressed(binding, 0, 0);
            readPcInput(current);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && get(Fields.PC_HELD, current) != null) {
            set(Fields.PC_SELECTED, current, null);
            set(Fields.PC_HELD, current, null);
            PixelmonText.say(PixelmonText.tr("pc.cancel_move"), true);
            return true;
        }
        if (key != GLFW.GLFW_KEY_TAB && key != GLFW.GLFW_KEY_I) return false;
        List<Target> controls = targets(current);
        if (controls.size() < PC_BOX_SLOTS + PC_PARTY_SLOTS) return false;
        Target focused = currentTarget(controls);
        if (key == GLFW.GLFW_KEY_I) {
            if (focused == null || !focused.id.startsWith("pc.slot.")) return true;
            StoragePosition pos = current.getPosAt(focused.centerX(), focused.centerY());
            Pokemon pokemon = current.getSlotAt(focused.centerX(), focused.centerY());
            PokemonStorage storage = pos == null ? null : pos.box < 0 ? ClientStorageManager.party : ClientStorageManager.openPC;
            if (pokemon != null && pokemon.getPosition() != null && storage != null) {
                Minecraft.getInstance().setScreen(new PokeCheckerScreen(storage, pokemon.getPosition(), current));
            } else PixelmonText.say(PixelmonText.tr("pc.empty_slot"), true);
            return true;
        }
        List<Target> sections = new ArrayList<>();
        sections.add(controls.get(0));
        sections.add(controls.get(PC_BOX_SLOTS));
        if (controls.size() > PC_BOX_SLOTS + PC_PARTY_SLOTS) sections.add(controls.get(PC_BOX_SLOTS + PC_PARTY_SLOTS));
        int section = focused == null ? -1 : focused.id.startsWith("pc.slot.")
                ? (controls.indexOf(focused) < PC_BOX_SLOTS ? 0 : 1) : 2;
        int direction = (modifiers & GLFW.GLFW_MOD_SHIFT) == 0 ? 1 : -1;
        int next = section < 0 ? (direction > 0 ? 0 : sections.size() - 1) : Math.floorMod(section + direction, sections.size());
        focus(sections.get(next));
        return true;
    }

    private void pcMove(PCScreen current, Target focused) {
        Pokemon before = get(Fields.PC_HELD, current);
        Pokemon destination = current.getSlotAt(focused.centerX(), focused.centerY());
        current.mouseClicked(focused.centerX(), focused.centerY(), 0);
        current.mouseReleased(focused.centerX(), focused.centerY(), 0);
        Pokemon held = get(Fields.PC_HELD, current);
        Target updated = currentTarget(targets(current));
        if (updated != null) selection = updated;
        if (held != null) {
            PixelmonText.say(PixelmonText.tr(held == before ? "pc.cannot_move" : "pc.picked", PixelmonText.pokemon(held, false)), true);
        } else if (before != null) {
            Pokemon moved = current.getSlotAt(focused.centerX(), focused.centerY());
            String key = moved != before ? "pc.cancel_move" : destination == null ? "pc.placed" : "pc.swapped";
            PixelmonText.say(PixelmonText.tr(key, PixelmonText.pokemon(before, false)), true);
        } else readTarget(current, focused);
    }

    private static String pcHeading(PCScreen current) {
        Integer box = get(Fields.PC_BOX, current);
        PCStorage storage = get(Fields.PC_STORAGE, current);
        if (box == null || storage == null) return PixelmonText.tr("pc.title");
        if (storage == PCScreen.search) {
            TextFieldWidget search = get(Fields.PC_SEARCH, current);
            return PixelmonText.tr("pc.results", box + 1, Math.max(1, storage.getBoxCount()), search == null ? "" : search.getValue());
        }
        Button boxButton = get(Fields.PC_NAME_BUTTON, current);
        String label = boxButton == null ? "" : boxButton.getMessage().getString();
        return PixelmonText.tr("pc.location", box + 1, storage.getBoxCount(), label);
    }

    private void pcTargets(PCScreen current, List<Target> result) {
        Integer left = get(Fields.PC_LEFT, current);
        Integer top = get(Fields.PC_TOP, current);
        Integer footerLeft = get(Fields.PC_FOOTER_LEFT, current);
        Integer footerTop = get(Fields.PC_FOOTER_TOP, current);
        if (left == null || top == null || footerLeft == null || footerTop == null) return;
        for (int i = 0; i < PC_BOX_SLOTS; i++) {
            pcSlot(current, result, i, left + i % 6 * 30, top + 5 + i / 6 * 28, false);
        }
        for (int i = 0; i < PC_PARTY_SLOTS; i++) {
            pcSlot(current, result, i, footerLeft + i * 30, footerTop + 3, true);
        }
        addPcArrow(result, "page.1", get(Fields.PC_PREVIOUS, current), "page.previous");
        addPcArrow(result, "page.0", get(Fields.PC_NEXT, current), "page.next");
    }

    private void pcSlot(PCScreen current, List<Target> result, int i, int x, int y, boolean party) {
        Pokemon pokemon = current.getSlotAt(x + 15, y + 14);
        String label = PixelmonText.tr(party ? "party.slot" : "pc.slot", i + 1, PixelmonText.pokemon(pokemon, false));
        result.add(new Target("pc.slot." + (party ? PC_BOX_SLOTS + i : i), x, y, 30, 28, label));
    }

    private void addPcArrow(List<Target> result, String id, Button button, String key) {
        if (button != null && button.visible && button.active) addWidget(result, id, button, PixelmonText.tr(key));
    }

    private void battleMenuTargets(BattleMenuElement<?> menu, List<Target> result) {
        widgetTargets(menu.getPageButtons(), "battle.list.", result);
        MenuReuseElement reuse = get(Fields.MENU_REUSE, menu);
        if (reuse != null) {
            String message = get(Fields.REUSE_MESSAGE, reuse);
            addCustom(result, "battle.reuse", reuse, Fields.MENU_BOUNDS, message);
        }
        String back = screen instanceof BattleScreen && ((BattleScreen) screen).bm != null
                && ((BattleScreen) screen).bm.getMode() == BattleMode.CHOOSE_BAG && ((BattleScreen) screen).bm.bagSection != null
                ? "battle.back_bag" : "battle.back";
        battleMenuBack(menu, result, back, true);
    }

    private void battleMenuBack(BattleMenuElement<?> menu, List<Target> result, String back, boolean pages) {
        Integer x = get(Fields.MENU_X, menu);
        Integer y = get(Fields.MENU_Y, menu);
        Integer height = get(Fields.MENU_HEIGHT, menu);
        Integer page = get(Fields.MENU_PAGE, menu);
        if (x == null || y == null || height == null || height <= 0 || page == null) return;
        int bottom = y + height;
        result.add(new Target("battle.back", x, bottom - 30, 30, 30, PixelmonText.tr(back)));
        if (!pages) return;
        if (page > 1) {
            result.add(new Target("page.1", 62, bottom - 39, 8, 8, PixelmonText.tr("page.previous")));
        }
        if (page * 6 < menu.getAllButtons().size()) {
            result.add(new Target("page.0", 100, bottom - 39, 8, 8, PixelmonText.tr("page.next")));
        }
    }

    private void attackTargets(BattleScreen battle, List<Target> result) {
        if (battle.pokemonOverlay instanceof OverlayNew && battle.bm.targetted != null) {
            OverlayNew overlay = (OverlayNew) battle.pokemonOverlay;
            for (OpponentElement enemy : NativeScreens.<OpponentElement>list(Fields.OVERLAY_ENEMIES, overlay)) {
                attackTarget(battle, enemy, enemy.getEnemy(), true, result);
            }
            for (Field group : new Field[] {Fields.OVERLAY_OURS, Fields.OVERLAY_ALLIES}) {
                for (AllyElement ally : NativeScreens.<AllyElement>list(group, overlay)) {
                    attackTarget(battle, ally, ally.getAlly(), false, result);
                }
            }
        }
        result.add(new Target("battle.back", battle.getGuiWidth() / 2 + 137, battle.getGuiHeight() - 11,
                11, 10, PixelmonText.tr("battle.back")));
    }

    private void attackTarget(BattleScreen battle, PixelmonWidget widget, PixelmonClientData pokemon,
                              boolean enemy, List<Target> result) {
        if (pokemon == null || pokemon.species == null) return;
        Integer x = get(Fields.MENU_X, widget);
        Integer y = get(Fields.MENU_Y, widget);
        Integer width = get(Fields.MENU_BOUNDS[2], widget);
        Integer height = get(Fields.MENU_HEIGHT, widget);
        if (x == null || y == null || width == null || height == null || width <= 0 || height <= 0) return;
        int centerX = x + width / 2;
        int centerY = y + height / 2;
        int side = enemy ? 1 : 0;
        int index = enemy ? battle.pokemonOverlay.mouseOverEnemyPokemon(battle.getGuiWidth(), battle.getGuiHeight(), centerX, centerY)
                : battle.pokemonOverlay.mouseOverUserPokemon(battle.getGuiWidth(), battle.getGuiHeight(),
                        battle.getGuiWidth(), battle.getGuiHeight(), centerX, centerY);
        if (battle.bm.targetted.length <= side || battle.bm.targetted[side] == null || index < 0
                || index >= battle.bm.targetted[side].length || !battle.bm.targetted[side][index]) return;
        String text = PixelmonText.tr(enemy ? "battle.opponent" : "battle.ally", PixelmonText.combatant(pokemon, enemy));
        result.add(new Target("battle.target." + pokemon.pokemonUUID, x, y, width, height, text));
    }

    private void starterTargets(ChooseStarterScreen starter, List<Target> result) {
        List<Starter> available = StarterList.getStarters();
        boolean[] options = get(Fields.STARTER_OPTIONS, starter);
        for (StarterButton widget : NativeScreens.<StarterButton>list(Fields.STARTER_BUTTONS, starter)) {
            int index = widget.getID();
            if (index >= 0 && index < available.size() && options != null && widget.visible && widget.active) {
                Pokemon display = available.get(index).getDisplay(options);
                if (display != null) addWidget(result, "starter." + index, widget, PixelmonText.pokemon(display, false));
            }
        }
        List<SWSHButton> commands = list(Fields.STARTER_COMMANDS, starter);
        for (int i = 0; i < commands.size(); i++) {
            SWSHButton button = commands.get(i);
            if (button.isInteractable()) {
                addCustom(result, "command." + i, button, Fields.STARTER_BOUNDS, get(Fields.STARTER_LABEL, button));
            }
        }
        List<Button> pages = list(Fields.STARTER_PAGES, starter);
        for (int i = 0; i < pages.size(); i++) {
            Button page = pages.get(i);
            if (page.visible && page.active) {
                addWidget(result, "page." + i, page, PixelmonText.tr(i == 0 ? "page.next" : "page.previous"));
            }
        }
    }

    private void widgetTargets(List<? extends IGuiEventListener> widgets, String prefix, List<Target> result) {
        for (int i = 0; i < widgets.size(); i++) {
            if (!(widgets.get(i) instanceof Widget)) continue;
            Widget widget = (Widget) widgets.get(i);
            if (!widget.visible || widget.getWidth() <= 0 || widget.getHeight() <= 0) continue;
            if (!(widget instanceof Button)) {
                if (!widget.active || !"screen.".equals(prefix)) continue;
                String name = widget instanceof TextFieldWidget ? fieldLabel((TextFieldWidget) widget) : widget.getMessage().getString();
                addWidget(result, prefix + i, widget, name.trim().isEmpty() ? PixelmonText.tr("control", i + 1) : name);
                continue;
            }
            Button button = (Button) widgets.get(i);
            if (!button.visible || (!button.active && !(button instanceof ActionButton) && !(button instanceof ChooseAttack.MoveButton))) continue;
            String label = button.getMessage().getString();
            if (button instanceof ActionButton) {
                ActionButton action = (ActionButton) button;
                label = PixelmonText.tr("battle.button." + action.button.name().toLowerCase(Locale.ROOT));
                if (!button.active) label = PixelmonText.tr("minecraft.unavailable", label);
            } else if (button instanceof ChooseAttack.MoveButton) {
                ChooseAttack.MoveButton move = (ChooseAttack.MoveButton) button;
                label = attackLabel(move);
                if (!label.isEmpty()) {
                    boolean enabled = attackAvailable(move);
                    if (!enabled) label = PixelmonText.tr("minecraft.unavailable", label);
                    result.add(new Target(prefix + i, button.x, button.y, button.getWidth(), button.getHeight(), label, enabled));
                }
                continue;
            } else if (button instanceof ItemMenuButton) {
                String category = get(Fields.BAG_ITEM_TITLE, button);
                if (category != null && !category.isEmpty()) label = category;
                else {
                    label = PixelmonText.item(((ItemMenuButton) button).getStack());
                    Integer count = get(Fields.BAG_ITEM_COUNT, button);
                    if (count != null && count > 0) label += ". " + PixelmonText.tr("battle.item_count", count);
                }
            } else if (button instanceof PokemonMenuButton && ((PokemonMenuButton) button).getPig() != null) {
                label = PixelmonText.combatant(((PokemonMenuButton) button).getPig(), false);
            } else if (button instanceof PokeCheckerTabsScreen && label.isEmpty()) {
                switch (((PokeCheckerTabsScreen) button).getID()) {
                    case 0: label = PixelmonText.tr("party.card.close"); break;
                    case 4:
                    case 6: label = PixelmonText.tr("party.card.rename"); break;
                    case 5:
                        Pokemon pokemon = get(Fields.SUMMARY_POKEMON, screen);
                        label = PixelmonText.tr(pokemon != null && pokemon.doesLevel()
                                ? "party.card.leveling.on" : "party.card.leveling.off");
                        break;
                    case 7: label = PixelmonText.tr("party.card.learnable.title"); break;
                    case 8: label = PixelmonText.tr("party.card.ribbons.title"); break;
                    default: break;
                }
            } else if (button instanceof RibbonButton) {
                Ribbon ribbon = get(Fields.RIBBON, button);
                if (ribbon != null) label = ribbon.getType().getValue()
                        .map(type -> type.getLocalizedName() + ". " + type.getDescription().getString()).orElse(ribbon.getType().getKey());
            }
            if (label.trim().isEmpty() && "screen.".equals(prefix) && !(screen instanceof BattleScreen)
                    && !(screen instanceof PCScreen) && !(screen instanceof PokeCheckerScreen)) {
                label = PixelmonText.tr("control", i + 1);
            }
            if (!label.trim().isEmpty()) addWidget(result, prefix + i, button, label);
        }
    }

    private String attackLabel(ChooseAttack.MoveButton button) {
        Attack attack = button.getAttack();
        if (attack == null || attack.getMove() == null) return "";
        String text = PixelmonText.move(attack);
        String displayed = get(Fields.MOVE_NAME, button);
        if (displayed == null || displayed.isEmpty() || displayed.equals(attack.getMove().getLocalizedName())) return text;
        Integer power = get(Fields.MOVE_POWER, button);
        if (screen instanceof BattleScreen) {
            ClientBattleManager battle = ((BattleScreen) screen).bm;
            if (battle != null && battle.showZMoves && battle.getCurrentPokemon() != null) {
                ZMove move = attack.getMove().getZMove(battle.getCurrentPokemon(), false);
                if (move != null) power = move.basePower;
            }
        }
        String variant = power != null && power > 0 ? displayed + ". " + PixelmonText.tr("move.power", power) : displayed;
        return variant + ". " + PixelmonText.tr("move.base", text);
    }

    private boolean attackAvailable(ChooseAttack.MoveButton button) {
        if (!button.active) return false;
        Attack move = button.getAttack();
        if (move == null || move.getMove() == null) return false;
        if (move.isAttack(AttackRegistry.STRUGGLE)) return true;
        if (move.pp <= 0) return false;
        if (!move.getDisabled()) return true;
        boolean maxMove = Boolean.TRUE.equals(get(Fields.MOVE_DYNAMAXING, button))
                || Boolean.TRUE.equals(get(Fields.MOVE_DYNAMAXED, button));
        if (maxMove && !Boolean.TRUE.equals(get(Fields.MOVE_ASSAULT_VEST, button))) return true;
        ClientBattleManager battle = screen instanceof BattleScreen ? ((BattleScreen) screen).bm : null;
        return battle != null && battle.showZMoves && battle.getCurrentPokemon() != null
                && move.getMove().getZMove(battle.getCurrentPokemon(), false) != null;
    }

    private static void addWidget(List<Target> result, String id, Widget widget, String label) {
        result.add(new Target(id, widget.x, widget.y, widget.getWidth(), widget.getHeight(), label, widget.active));
    }

    private static void addCustom(List<Target> result, String id, Object object, Field[] rectangle, String label) {
        if (label == null || label.trim().isEmpty() || rectangle.length != 4) return;
        Number x = get(rectangle[0], object);
        Number y = get(rectangle[1], object);
        Number width = get(rectangle[2], object);
        Number height = get(rectangle[3], object);
        if (x != null && y != null && width != null && height != null) {
            result.add(new Target(id, x.intValue(), y.intValue(), width.intValue(), height.intValue(), label));
        }
    }

    static void outline(MatrixStack pose, int x, int y, int width, int height) {
        int color = 0xFFFFFF80;
        AbstractGui.fill(pose, x - 1, y - 1, x + width + 1, y, color);
        AbstractGui.fill(pose, x - 1, y + height, x + width + 1, y + height + 1, color);
        AbstractGui.fill(pose, x - 1, y, x, y + height, color);
        AbstractGui.fill(pose, x + width, y, x + width + 1, y + height, color);
    }

    static Field field(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException | RuntimeException error) {
            LogManager.getLogger(PixelmonAccess.ID).warn("Pixelmon field unavailable: {}.{}", owner.getName(), name);
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    static <T> T get(Field field, Object target) {
        if (field == null || !java.lang.reflect.Modifier.isStatic(field.getModifiers())
                && !field.getDeclaringClass().isInstance(target)) return null;
        try {
            return (T) field.get(target);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException(error);
        }
    }

    static void set(Field field, Object target, Object value) {
        if (field == null) return;
        try {
            field.set(target, value);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException(error);
        }
    }

    private static <T> List<T> list(Field field, Object target) {
        List<T> list = get(field, target);
        return list == null ? Collections.emptyList() : list;
    }

    private static Field[] bounds(Class<?> owner) {
        return new Field[] { field(owner, "x"), field(owner, "y"), field(owner, "w"), field(owner, "h") };
    }

    private static final class Fields {
        private static final Field PACK_CARDS = field(PackScreen.class, "cards");
        private static final Field PACK_VIEWED = field(PackScreen.class, "viewed");
        private static final Field SELECT_MOVE_POKEMON = field(SelectMoveScreen.class, "pokemon");
        private static final Field LOOT_DROPS = field(ItemDropsScreen.class, "drops");
        private static final Field LOOT_HOVER = field(ItemDropsScreen.class, "mouseOverIndex");
        private static final Field STARTER_PHASE = field(ChooseStarterScreen.class, "currentScreen");
        private static final Field STARTER_BUTTONS = field(ChooseStarterScreen.class, "starterButtons");
        private static final Field STARTER_COMMANDS = field(ChooseStarterScreen.class, "buttons");
        private static final Field STARTER_OPTIONS = field(ChooseStarterScreen.class, "options");
        private static final Field STARTER_PAGES = field(ChooseStarterScreen.class, "pageButtons");
        private static final Field STARTER_LABEL = field(SWSHButton.class, "text");
        private static final Field[] STARTER_BOUNDS = bounds(SWSHButton.class);
        private static final Field BATTLE_PANEL = field(BattleScreen.class, "currentScreen");
        // Pixelmon adds the battle action buttons to Screen.buttons without registering them as children.
        private static final Field SCREEN_BUTTONS = screenButtons();
        private static final Field BATTLE_MENU = field(BattleMenuScreen.class, "menuElement");
        private static final Field BATTLE_EVOLUTION = field(ChooseAttack.class, "evoButton");
        private static final Field MOVE_NAME = field(ChooseAttack.MoveButton.class, "moveName");
        private static final Field MOVE_POWER = field(ChooseAttack.MoveButton.class, "displayedPower");
        private static final Field MOVE_DYNAMAXING = field(ChooseAttack.MoveButton.class, "willDynamax");
        private static final Field MOVE_DYNAMAXED = field(ChooseAttack.MoveButton.class, "isDynamaxed");
        private static final Field MOVE_ASSAULT_VEST = field(ChooseAttack.MoveButton.class, "holdingAssaultVest");
        private static final Field BATTLE_ITEM_RECIPIENTS = field(ApplyToPokemon.class, "pokeMenu");
        private static final Field BAG_ITEM_TITLE = field(ItemMenuButton.class, "title");
        private static final Field BAG_ITEM_COUNT = field(ItemMenuButton.class, "count");
        private static final Field OVERLAY_ENEMIES = field(OverlayNew.class, "opponents");
        private static final Field OVERLAY_ALLIES = field(OverlayNew.class, "allies");
        private static final Field OVERLAY_OURS = field(OverlayNew.class, "our");
        private static final Field MENU_PAGE = field(BattleMenuElement.class, "page");
        private static final Field MENU_X = field(PixelmonWidget.class, "x");
        private static final Field MENU_Y = field(PixelmonWidget.class, "y");
        private static final Field MENU_HEIGHT = field(PixelmonWidget.class, "height");
        private static final Field[] MENU_BOUNDS = {MENU_X, MENU_Y, field(PixelmonWidget.class, "width"), MENU_HEIGHT};
        private static final Field MENU_REUSE = field(BattleMenuElement.class, "reuseElement");
        private static final Field REUSE_MESSAGE = field(MenuReuseElement.class, "message");
        private static final Field NPC_DIALOGUE = field(DialogueScreen.class, "currentDialogue");
        private static final Field BATTLE_LOG = field(BattleLogElement.class, "messageLog");
        private static final Field BATTLE_MESSAGE = field(BattleLogElement.class, "activeMessage");
        private static final Field SUMMARY_POKEMON = field(PokeCheckerScreen.class, "pokemon");
        private static final Field SUMMARY_STORAGE = field(PokeCheckerScreen.class, "storage");
        private static final Field SUMMARY_POSITION = field(PokeCheckerScreen.class, "position");
        private static final Field SUMMARY_PARENT = field(PokeCheckerScreen.class, "parent");
        private static final Field SUMMARY_LEFT = field(PokeCheckerScreen.class, "guiLeft");
        private static final Field SUMMARY_TOP = field(PokeCheckerScreen.class, "guiTop");
        private static final Field TM_CATEGORY = field(PokeCheckerTMsScreen.class, "selectedMoveset");
        private static final Field TM_SELECTED = field(PokeCheckerTMsScreen.class, "selectedNumber");
        private static final Field TM_SCROLL = field(PokeCheckerTMsScreen.class, "scrollPos");
        private static final Field TM_EGG_MOVES = field(PokeCheckerTMsScreen.class, "eggMoves");
        private static final Field RIBBON = field(RibbonButton.class, "ribbon");
        private static final Field PC_STORAGE = field(PokemonScreen.class, "storage");
        private static final Field PC_HELD = field(PokemonScreen.class, "selectedPokemon");
        private static final Field PC_SELECTED = field(PokemonScreen.class, "selected");
        private static final Field PC_NAME_BUTTON = field(PCScreen.class, "boxButton");
        private static final Field PC_BOX = field(PokemonScreen.class, "boxNumber");
        private static final Field PC_LEFT = field(PokemonScreen.class, "pcLeft");
        private static final Field PC_TOP = field(PokemonScreen.class, "pcTop");
        private static final Field PC_FOOTER_LEFT = field(PokemonScreen.class, "footerLeft");
        private static final Field PC_FOOTER_TOP = field(PokemonScreen.class, "footerTop");
        private static final Field PC_PREVIOUS = field(PCScreen.class, "leftArrow");
        private static final Field PC_NEXT = field(PCScreen.class, "rightArrow");
        private static final Field PC_SEARCH = field(PCScreen.class, "searchField");
        private static final Field PC_RENAME = field(PCScreen.class, "nameField");
        private static final Field RAID_DATA = field(RaidStartScreen.class, "raid");
        private static final Field RAID_BUTTONS = field(RaidStartScreen.class, "buttons");
        private static final Field RAID_LABEL = field(RaidButton.class, "text");
        private static final Field[] RAID_BOUNDS = bounds(RaidButton.class);

        private static Field screenButtons() {
            try {
                return ObfuscationReflectionHelper.findField(Screen.class, "field_230710_m_");
            } catch (ObfuscationReflectionHelper.UnableToFindFieldException error) {
                return field(Screen.class, "buttons");
            }
        }
    }

    private static final class Target {
        private final String id;
        private final int x, y, width, height;
        private final String text;
        private final boolean enabled;

        private Target(String id, int x, int y, int width, int height, String text) {
            this(id, x, y, width, height, text, true);
        }

        private Target(String id, int x, int y, int width, int height, String text, boolean enabled) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.text = text;
            this.enabled = enabled;
        }

        private int centerX() { return x + width / 2; }
        private int centerY() { return y + height / 2; }
    }
}
