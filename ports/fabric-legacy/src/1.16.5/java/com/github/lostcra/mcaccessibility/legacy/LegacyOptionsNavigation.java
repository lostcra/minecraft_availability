package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.navigation.SlotNavigation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

public final class LegacyOptionsNavigation {
    private LegacyOptionsNavigation() {}

    public static boolean key(Screen screen, int key, int scanCode, int modifiers) {
        if (screen == null || !LegacySpeech.isEnabled() || !AccessibilityConfig.get().isScreenNarrationEnabled()) return false;
        if ((modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT)) != 0) return false;
        OptionsList options = null;
        for (GuiEventListener child : screen.children()) {
            if (child instanceof OptionsList) options = (OptionsList) child;
        }
        if (options == null) return false;
        List<AbstractWidget> controls = new ArrayList<>();
        for (OptionsList.Entry row : options.children()) {
            for (GuiEventListener child : row.children()) add(controls, child);
        }
        for (GuiEventListener child : screen.children()) add(controls, child);
        if (controls.isEmpty()) return false;
        GuiEventListener focused = screen.getFocused();
        int index = controls.indexOf(focused);
        if (index >= 0 && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE
                || focused instanceof AbstractSliderButton && (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT))) {
            AbstractWidget widget = controls.get(index);
            String before = widget.getMessage().getString();
            boolean used = widget.keyPressed(key, scanCode, modifiers);
            String after = widget.getMessage().getString();
            if (used && !after.equals(before)) LegacySpeech.speak(after);
            return used;
        }
        AbstractWidget next;
        if (key == GLFW.GLFW_KEY_TAB || key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            int step = key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_TAB && (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? -1 : 1;
            int target = index < 0 ? (step == 1 ? 0 : controls.size() - 1) : Math.floorMod(index + step, controls.size());
            next = controls.get(target);
        } else if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            next = index < 0 ? controls.get(0) : SlotNavigation.findNeighbor(controls, controls.get(index),
                    key == GLFW.GLFW_KEY_LEFT ? -1 : 1, 0, false, widget -> widget.x, widget -> widget.y);
            if (next == null) return true;
        } else return false;
        if (focused instanceof AbstractWidget && ((AbstractWidget) focused).isFocused()) focused.changeFocus(false);
        if (!next.isFocused()) next.changeFocus(true);
        screen.setFocused(next);
        for (int i = 0; i < options.children().size(); i++) {
            if (options.children().get(i).children().contains(next)) {
                options.setScrollAmount(i * 25 - screen.height / 2.0 + 26);
                break;
            }
        }
        return true;
    }

    private static void add(List<AbstractWidget> controls, GuiEventListener item) {
        if (item instanceof AbstractWidget) {
            AbstractWidget widget = (AbstractWidget) item;
            if (widget.active && widget.visible) controls.add(widget);
        }
    }
}
