package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.legacy.mixin.ScreenAccess;
import com.github.lostcra.mcaccessibility.navigation.SlotNavigation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.ControlsScreen;
import org.lwjgl.glfw.GLFW;

public final class LegacyOptionsNavigation {
    private LegacyOptionsNavigation() {}

    public static boolean key(Screen screen, int key, int scanCode, int modifiers) {
        if (screen == null || !LegacySpeech.isEnabled() || !AccessibilityConfig.get().isScreenNarrationEnabled()) return false;
        if ((modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT)) != 0) return false;
        if (screen instanceof ControlsScreen && ((ControlsScreen) screen).selectedKey != null) return false;
        ContainerObjectSelectionList<?> options = null;
        for (GuiEventListener child : screen.children()) {
            if (child instanceof ContainerObjectSelectionList) options = (ContainerObjectSelectionList<?>) child;
        }
        if (options == null) return false;
        List<AbstractWidget> controls = new ArrayList<>();
        for (ContainerObjectSelectionList.Entry<?> row : options.children()) {
            for (GuiEventListener child : row.children()) add(controls, child);
        }
        for (GuiEventListener child : screen.children()) add(controls, child);
        if (controls.isEmpty()) return false;
        GuiEventListener focused = screen.getFocused();
        if (focused == options && options.getFocused() != null) focused = options.getFocused().getFocused();
        if (focused instanceof EditBox && key != GLFW.GLFW_KEY_TAB && key != GLFW.GLFW_KEY_UP
                && key != GLFW.GLFW_KEY_DOWN) return false;
        int index = controls.indexOf(focused);
        if (index >= 0 && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE
                || focused instanceof AbstractSliderButton && (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT))) {
            AbstractWidget widget = controls.get(index);
            String before = LegacyAccessibility.describe(widget);
            boolean used = widget.keyPressed(key, scanCode, modifiers);
            String after = LegacyAccessibility.describe(widget);
            if (used && !after.equals(before)) LegacyAccessibility.announceWidget(after);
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
        for (ContainerObjectSelectionList.Entry<?> row : options.children()) {
            if (row.children().contains(next)) {
                ((ScreenAccess.Rows) options).mcaccess$show(row);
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
