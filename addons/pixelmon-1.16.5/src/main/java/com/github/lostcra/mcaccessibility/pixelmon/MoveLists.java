package com.github.lostcra.mcaccessibility.pixelmon;

import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.battles.attacks.Attack;
import com.pixelmonmod.pixelmon.client.gui.chooseMoveset.ChooseMovesetScreen;
import com.pixelmonmod.pixelmon.client.gui.npc.RelearnerScreen;
import com.pixelmonmod.pixelmon.client.gui.npc.TutorScreen;
import com.pixelmonmod.pixelmon.entities.npcs.NPCTutor.LearnableMove;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** The three move pickers use scrolling lists rather than one widget per attack. */
final class MoveLists {
    private static final Field COST = NativeScreens.field(RelearnerScreen.class, "cost");
    private static final Field POKEMON = NativeScreens.field(TutorScreen.class, "pokemon");
    private int index = -1;
    private boolean chosen;
    private Object announced;

    static boolean supports(Screen screen) {
        return screen instanceof TutorScreen || screen instanceof RelearnerScreen || screen instanceof ChooseMovesetScreen;
    }

    boolean key(Screen screen, int key) {
        boolean activate = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        boolean switchList = screen instanceof ChooseMovesetScreen && (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT);
        if (key == GLFW.GLFW_KEY_TAB) {
            index = -1;
            announced = null;
            return false;
        }
        if (!switchList && !activate && key != GLFW.GLFW_KEY_UP && key != GLFW.GLFW_KEY_DOWN
                && key != GLFW.GLFW_KEY_HOME && key != GLFW.GLFW_KEY_END && key != GLFW.GLFW_KEY_R) return false;
        if (activate && index < 0) return false;
        if (switchList) {
            chosen = key == GLFW.GLFW_KEY_RIGHT;
            index = 0;
        }
        List<?> items = screen instanceof TutorScreen ? TutorScreen.moveList
                : screen instanceof RelearnerScreen ? RelearnerScreen.attackList
                : chosen ? ChooseMovesetScreen.chosenAttackList : ChooseMovesetScreen.mainAttackList;
        if (items == null || items.isEmpty()) {
            announced = null;
            PixelmonText.say(PixelmonText.tr("empty"), true);
            return true;
        }
        if (key == GLFW.GLFW_KEY_HOME) index = 0;
        if (key == GLFW.GLFW_KEY_END) index = items.size() - 1;
        if (key == GLFW.GLFW_KEY_UP) index = index <= 0 ? items.size() - 1 : index - 1;
        if (key == GLFW.GLFW_KEY_DOWN) index = (index + 1) % items.size();
        index = Math.max(0, Math.min(index, items.size() - 1));
        Object entry = items.get(index);
        // Never pay for a different entry if the server changed the list since it was read.
        if (activate && entry != null && entry == announced) {
            if (screen instanceof TutorScreen) {
                ((TutorScreen) screen).elementClicked(TutorScreen.moveList, index);
            } else if (screen instanceof RelearnerScreen) {
                ((RelearnerScreen) screen).elementClicked(RelearnerScreen.attackList, index);
            } else {
                ((ChooseMovesetScreen) screen).elementClicked(chosen
                        ? ChooseMovesetScreen.chosenAttackList : ChooseMovesetScreen.mainAttackList, index);
                PixelmonText.say(PixelmonText.tr("moves.count", ChooseMovesetScreen.chosenAttackList.size()), true);
            }
            announced = null;
            return true;
        }
        List<String> lines = new ArrayList<>();
        lines.add(PixelmonText.tr(chosen ? "moves.selected" : "moves.entry", index + 1, items.size()));
        announced = entry;
        if (entry instanceof LearnableMove) {
            LearnableMove move = (LearnableMove) entry;
            Pokemon pokemon = NativeScreens.get(POKEMON, screen);
            if (move.attack() != null) lines.add(PixelmonText.learnableMove(move.attack()));
            if (!move.learnable() || move.attack() == null || pokemon == null || pokemon.getMoveset().hasAttack(move.attack())) {
                lines.add(PixelmonText.tr("moves.unavailable"));
                announced = null;
            }
            if (move.costs() != null) for (ItemStack cost : move.costs()) addCost(lines, cost);
        } else if (entry instanceof Attack) {
            lines.add(PixelmonText.move((Attack) entry));
            addCost(lines, NativeScreens.get(COST, screen));
        } else {
            announced = null;
            lines.add(PixelmonText.tr("empty"));
        }
        PixelmonText.say(PixelmonText.sentences(lines), true);
        return true;
    }

    private static void addCost(List<String> lines, ItemStack cost) {
        if (cost != null && !cost.isEmpty()) lines.add(PixelmonText.tr("moves.cost", PixelmonText.item(cost)));
    }
}
