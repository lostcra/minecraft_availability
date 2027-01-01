package com.github.lostcra.mcaccessibility.forge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.advancements.AdvancementEntryGui;
import net.minecraft.client.gui.advancements.AdvancementTabGui;
import net.minecraft.client.gui.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.multiplayer.ClientAdvancementManager;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import org.lwjgl.glfw.GLFW;

final class AdvancementReader {
    private AdvancementsScreen screen;
    private AdvancementTabGui tab;
    private Advancement focus;

    void update(Screen current) {
        if (!(current instanceof AdvancementsScreen) || !ForgeSpeech.enabled()
                || !ForgeSpeech.config().isAdvancementNarrationEnabled()) {
            screen = null;
            tab = null;
            focus = null;
            return;
        }
        AdvancementTabGui selected = ObfuscationReflectionHelper.getPrivateValue(
                AdvancementsScreen.class, (AdvancementsScreen) current, "field_191940_s");
        if (screen == current && tab == selected) return;
        screen = (AdvancementsScreen) current;
        tab = selected;
        focus = tab == null ? null : tab.getAdvancement();
        announce(true);
    }

    boolean key(Screen current, int key, int modifiers) {
        if (!(current instanceof AdvancementsScreen) || !ForgeSpeech.config().isKeyboardAdvancementsNav()) return false;
        update(current);
        if (screen == null) return false;
        if (key == GLFW.GLFW_KEY_TAB) {
            Map<Advancement, AdvancementTabGui> tabs = ObfuscationReflectionHelper.getPrivateValue(
                    AdvancementsScreen.class, screen, "field_191947_i");
            if (tabs.size() <= 1) {
                announce(true);
                return true;
            }
            List<Advancement> roots = new ArrayList<>(tabs.keySet());
            int index = tab == null ? -1 : roots.indexOf(tab.getAdvancement());
            int step = (modifiers & GLFW.GLFW_MOD_SHIFT) == 0 ? 1 : -1;
            ClientAdvancementManager manager = ObfuscationReflectionHelper.getPrivateValue(
                    AdvancementsScreen.class, screen, "field_191946_h");
            manager.setSelectedTab(roots.get(Math.floorMod(index + step, roots.size())), true);
            update(current);
            return true;
        }
        if (key == GLFW.GLFW_KEY_R) {
            announce(false);
            return true;
        }
        if (focus == null) return false;
        Advancement next = null;
        switch (key) {
            case GLFW.GLFW_KEY_LEFT:
                next = focus.getParent();
                break;
            case GLFW.GLFW_KEY_RIGHT:
                List<Advancement> children = children(focus);
                if (!children.isEmpty()) next = children.get(0);
                break;
            case GLFW.GLFW_KEY_UP:
            case GLFW.GLFW_KEY_DOWN:
                List<Advancement> siblings = children(focus.getParent());
                int index = siblings.indexOf(focus) + (key == GLFW.GLFW_KEY_UP ? -1 : 1);
                if (index >= 0 && index < siblings.size()) next = siblings.get(index);
                break;
            default: return false;
        }
        if (visible(next)) focus = next;
        announce(false);
        return true;
    }

    private List<Advancement> children(Advancement parent) {
        List<Advancement> result = new ArrayList<>();
        if (parent != null) for (Advancement child : parent.getChildren()) {
            if (visible(child)) result.add(child);
        }
        return result;
    }

    private AdvancementProgress progress(Advancement advancement) {
        return ObfuscationReflectionHelper.getPrivateValue(AdvancementEntryGui.class,
                screen.getAdvancementWidget(advancement), "field_191836_n");
    }

    private boolean visible(Advancement advancement) {
        if (advancement == null || advancement.getDisplay() == null || screen.getAdvancementWidget(advancement) == null) return false;
        if (!advancement.getDisplay().isHidden()) return true;
        AdvancementProgress progress = progress(advancement);
        return progress != null && progress.isDone();
    }

    private void announce(boolean opened) {
        if (!visible(focus)) {
            ForgeSpeech.speak(tr("empty"));
            return;
        }
        DisplayInfo display = focus.getDisplay();
        AdvancementProgress progress = progress(focus);
        String status = progress != null && progress.isDone() ? tr("completed") : tr("incomplete");
        if (progress != null && !progress.isDone()) status += ". " + tr("progress", Math.round(progress.getPercent() * 100));
        String title = display.getTitle().getString();
        ForgeSpeech.speak((opened ? tr("opened", title) : title) + ". " + display.getDescription().getString() + ". " + status);
    }

    private static String tr(String key, Object... args) {
        return I18n.get("mcaccessibility.advancements." + key, args);
    }
}
