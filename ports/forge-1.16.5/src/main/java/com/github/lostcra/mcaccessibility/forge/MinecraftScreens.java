package com.github.lostcra.mcaccessibility.forge;

import com.github.lostcra.mcaccessibility.navigation.SlotNavigation;
import com.mojang.blaze3d.matrix.MatrixStack;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.IGuiEventListener;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ConfirmBackupScreen;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.ControlsScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.ErrorScreen;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.screen.MultiplayerScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ServerSelectionList;
import net.minecraft.client.gui.screen.WorldSelectionList;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.client.gui.widget.list.AbstractList;
import net.minecraft.client.gui.widget.list.KeyBindingList;
import net.minecraft.client.gui.widget.list.OptionsRowList;
import net.minecraft.client.resources.Language;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.storage.WorldSummary;
import net.minecraftforge.fml.client.gui.widget.ModListWidget;
import org.lwjgl.glfw.GLFW;

final class MinecraftScreens {
    private Screen screen;
    private IGuiEventListener announced;
    private IGuiEventListener keyboardFocus;
    private String label;
    private TextFieldWidget editing;
    private String value;
    private int cursor;
    private int mouseX, mouseY;
    private Widget hovered;

    static boolean supports(Screen screen) {
        return screen != null && !ForgeAccessibility.handles(screen);
    }

    void update(Screen current) {
        if (screen != current) {
            screen = current;
            announced = null;
            keyboardFocus = null;
            label = null;
            editing = null;
            hovered = null;
            if (supports(current) && ForgeSpeech.config().isScreenNarrationEnabled()) {
                ForgeSpeech.say(ForgeSpeech.sentences(screenText(current)), true);
            }
        }
        if (supports(current) && ForgeSpeech.enabled() && ForgeSpeech.config().isScreenNarrationEnabled()) observe(current);
    }

    boolean key(Screen current, int key, int scanCode, int modifiers) {
        if (!ForgeSpeech.enabled() || !ForgeSpeech.config().isScreenNarrationEnabled() || !supports(current)) return false;
        if (current != screen) update(current);
        int command = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
        if ((modifiers & command) == command && key == GLFW.GLFW_KEY_R) {
            Set<String> lines = screenText(current);
            for (IGuiEventListener control : allControls(current)) {
                if (control instanceof Widget && !((Widget) control).visible) continue;
                String text = describe(current, control);
                if (!text.isEmpty() && control instanceof Widget && !((Widget) control).active) {
                    text = ForgeSpeech.tr("minecraft.unavailable", text);
                }
                ForgeSpeech.add(lines, text);
            }
            ForgeSpeech.say(ForgeSpeech.sentences(lines), true);
            return true;
        }
        // Chat handles completion, history and cursor movement itself.
        if (current instanceof ChatScreen || (modifiers & command) != 0
                || current instanceof ControlsScreen && ((ControlsScreen) current).selectedKey != null) return false;
        IGuiEventListener focused = current.getFocused();
        if (key == GLFW.GLFW_KEY_TAB) {
            List<IGuiEventListener> controls = controls(current);
            if (controls.isEmpty()) return false;
            int step = (modifiers & GLFW.GLFW_MOD_SHIFT) == 0 ? 1 : -1;
            int index = controls.indexOf(focused);
            if (index < 0 && step < 0) index = 0;
            focus(current, controls.get(Math.floorMod(index + step, controls.size())));
            return true;
        }
        if ((modifiers & GLFW.GLFW_MOD_SHIFT) != 0) return false;
        if (focused instanceof TextFieldWidget) return false;
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            if (focused instanceof WorldSelectionList && key != GLFW.GLFW_KEY_SPACE) {
                WorldSelectionList.Entry entry = ((WorldSelectionList) focused).getSelected();
                if (entry != null) {
                    entry.joinWorld();
                    return true;
                }
            }
            if (focused instanceof ServerSelectionList && current instanceof MultiplayerScreen && key != GLFW.GLFW_KEY_SPACE
                    && ((ServerSelectionList) focused).getSelected() instanceof ServerSelectionList.NormalEntry) {
                ((MultiplayerScreen) current).joinSelectedServer();
                return true;
            }
            return false;
        }
        int x = key == GLFW.GLFW_KEY_LEFT ? -1 : key == GLFW.GLFW_KEY_RIGHT ? 1 : 0;
        int y = key == GLFW.GLFW_KEY_UP ? -1 : key == GLFW.GLFW_KEY_DOWN ? 1 : 0;
        if (x == 0 && y == 0) return false;
        if (focused instanceof AbstractSlider && x != 0) return false;
        if (focused instanceof AbstractList && y != 0) {
            ((AbstractList<?>) focused).keyPressed(key, scanCode, modifiers);
            observe(current);
            return true;
        }
        List<IGuiEventListener> controls = controls(current);
        if (controls.isEmpty()) return false;
        IGuiEventListener next = controls.contains(focused)
                ? SlotNavigation.findNeighbor(controls, focused, x, y, true, MinecraftScreens::centerX, MinecraftScreens::centerY)
                : controls.get(0);
        if (next != null) focus(current, next);
        return true;
    }

    void draw(Screen current, MatrixStack pose, int x, int y) {
        if (!ForgeSpeech.config().isScreenNarrationEnabled()) return;
        if (current == screen && ForgeSpeech.enabled() && keyboardFocus == current.getFocused()
                && keyboardFocus instanceof Widget && ((Widget) keyboardFocus).visible) {
            Widget widget = (Widget) keyboardFocus;
            ForgeUi.outline(pose, widget.x, widget.y, widget.getWidth(), widget.getHeight());
        }
        if (current != screen || !supports(current) || (x == mouseX && y == mouseY)) return;
        mouseX = x;
        mouseY = y;
        Widget next = null;
        for (IGuiEventListener child : current.children()) {
            if (child instanceof OptionsRowList) {
                next = ((OptionsRowList) child).getMouseOver(x, y).orElse(next);
            } else if (child instanceof Widget && ((Widget) child).visible && child.isMouseOver(x, y)) {
                next = (Widget) child;
            }
        }
        if (next != null && next != hovered && next != keyboardFocus) ForgeSpeech.say(describe(current, next), true);
        hovered = next;
    }

    private void focus(Screen current, IGuiEventListener control) {
        IGuiEventListener previous = current.getFocused();
        if (previous != control) {
            if (previous instanceof TextFieldWidget) ((TextFieldWidget) previous).setFocus(false);
            current.setFocused(control);
            for (IGuiEventListener child : current.children()) {
                if (!(child instanceof OptionsRowList)) continue;
                OptionsRowList list = (OptionsRowList) child;
                for (int i = 0; i < list.children().size(); i++) {
                    if (list.children().get(i).children().contains(control)) {
                        Widget widget = (Widget) control;
                        if (widget.y < list.getTop() || widget.y + widget.getHeight() > list.getBottom()) {
                            list.setScrollAmount(i * 25 - (list.getBottom() - list.getTop()) / 2.0);
                        }
                        break;
                    }
                }
            }
            if (control instanceof TextFieldWidget) ((TextFieldWidget) control).setFocus(true);
            if (control instanceof AbstractList && ((AbstractList<?>) control).getSelected() == null) {
                control.keyPressed(GLFW.GLFW_KEY_DOWN, 0, 0);
            }
        }
        keyboardFocus = control;
        observe(current);
    }

    private void observe(Screen current) {
        IGuiEventListener focused = current.getFocused();
        TextFieldWidget field = focused instanceof TextFieldWidget ? (TextFieldWidget) focused : null;
        if (field == null && current instanceof ChatScreen) {
            field = field(current, ChatScreen.class, TextFieldWidget.class);
        }
        if (field != null && field.isFocused()) {
            observeText(current, field);
            return;
        }
        editing = null;
        if (focused == null) {
            announced = null;
            label = null;
            return;
        }
        String text = describe(current, focused);
        if (announced != focused || !text.equals(label)) {
            ForgeSpeech.say(text, true);
            announced = focused;
            label = text;
        }
    }

    private void observeText(Screen current, TextFieldWidget input) {
        String text = input.getValue();
        int position = input.getCursorPosition();
        if (editing != input) {
            ForgeSpeech.say(ForgeSpeech.sentences(Arrays.asList(describe(current, input), text)), true);
        } else if (!text.equals(value)) {
            int from = 0;
            while (from < text.length() && from < value.length() && text.charAt(from) == value.charAt(from)) from++;
            int to = text.length();
            int oldTo = value.length();
            while (to > from && oldTo > from && text.charAt(to - 1) == value.charAt(oldTo - 1)) {
                to--;
                oldTo--;
            }
            ForgeSpeech.say(to > from ? spokenText(text.substring(from, to))
                    : ForgeSpeech.tr("minecraft.deleted", spokenText(value.substring(from, oldTo))), true);
        } else if (position != cursor) {
            int start = Math.min(position, cursor);
            int end = Math.max(position, cursor);
            ForgeSpeech.say(spokenText(text.substring(start, end)), true);
        }
        editing = input;
        value = text;
        cursor = position;
        announced = input;
        label = describe(current, input);
    }

    private static String spokenText(String text) {
        return " ".equals(text) ? ForgeSpeech.tr("minecraft.space") : text;
    }

    private static List<IGuiEventListener> controls(Screen current) {
        List<IGuiEventListener> controls = new ArrayList<>();
        for (IGuiEventListener child : allControls(current)) {
            if (child instanceof AbstractList || child instanceof Widget && ((Widget) child).visible
                    && ((Widget) child).active && !describe(current, child).isEmpty()) controls.add(child);
        }
        return controls;
    }

    private static List<IGuiEventListener> allControls(Screen current) {
        List<IGuiEventListener> controls = new ArrayList<>();
        for (IGuiEventListener child : current.children()) {
            if (child instanceof OptionsRowList) {
                for (OptionsRowList.Row row : ((OptionsRowList) child).children()) controls.addAll(row.children());
            } else {
                controls.add(child);
            }
        }
        return controls;
    }

    private static String describe(Screen current, IGuiEventListener control) {
        if (control instanceof AbstractList) {
            AbstractList<?> list = (AbstractList<?>) control;
            if (list.children().isEmpty()) return ForgeSpeech.tr("minecraft.list.empty");
            Object selected = list.getSelected();
            if (selected == null) return ForgeSpeech.tr("minecraft.list", list.children().size());
            String name = rowName(selected);
            return ForgeSpeech.tr("minecraft.row", list.children().indexOf(selected) + 1, list.children().size(), name).trim();
        }
        if (!(control instanceof Widget)) return "";
        Widget widget = (Widget) control;
        String text = widget.getMessage().getString().trim();
        if (!text.isEmpty()) return text;
        if (widget instanceof TextFieldWidget) return ForgeSpeech.tr("minecraft.text_field");
        if (current instanceof MainMenuScreen && widget.getWidth() == 20 && widget.getHeight() == 20) {
            return net.minecraft.client.resources.I18n.get(widget.x < current.width / 2
                    ? "options.language" : "options.accessibility");
        }
        return "";
    }

    private static String rowName(Object entry) {
        if (entry instanceof WorldSelectionList.Entry) {
            WorldSummary world = field(entry, WorldSelectionList.Entry.class, WorldSummary.class);
            if (world != null) return world.getLevelName().isEmpty() ? world.getLevelId() : world.getLevelName();
        }
        if (entry instanceof ServerSelectionList.NormalEntry) {
            return ((ServerSelectionList.NormalEntry) entry).getServerData().name;
        }
        if (entry instanceof ModListWidget.ModEntry) return ((ModListWidget.ModEntry) entry).getInfo().getDisplayName();
        if (entry instanceof KeyBindingList.Entry) {
            ITextComponent name = field(entry, entry.getClass(), ITextComponent.class);
            if (name != null) return name.getString();
        }
        Language language = field(entry, entry.getClass(), Language.class);
        return language == null ? "" : language.toString();
    }

    private static Set<String> screenText(Screen current) {
        Set<String> lines = new LinkedHashSet<>();
        ForgeSpeech.add(lines, current.getTitle().getString());
        if (current instanceof ConfirmScreen) {
            addDialogText(lines, current, ConfirmScreen.class);
        } else if (current instanceof ConfirmBackupScreen) {
            addDialogText(lines, current, ConfirmBackupScreen.class);
        } else if (current instanceof ErrorScreen) {
            addDialogText(lines, current, ErrorScreen.class);
        } else if (current instanceof DisconnectedScreen) {
            addDialogText(lines, current, DisconnectedScreen.class);
        }
        return lines;
    }

    private static void addDialogText(Set<String> lines, Screen screen, Class<?> type) {
        // The text field precedes the button labels in ConfirmScreen and is the only one on the other dialogs.
        ITextComponent description = field(screen, type, ITextComponent.class);
        if (description != null) ForgeSpeech.add(lines, description.getString());
    }

    // Field types remain the same between the development and production mappings.
    private static <T> T field(Object instance, Class<?> owner, Class<T> type) {
        for (Field field : owner.getDeclaredFields()) {
            if (field.getType() != type) continue;
            try {
                field.setAccessible(true);
                return type.cast(field.get(instance));
            } catch (IllegalAccessException error) {
                throw new IllegalStateException(error);
            }
        }
        return null;
    }

    private static int centerX(IGuiEventListener control) {
        if (control instanceof AbstractList) {
            AbstractList<?> list = (AbstractList<?>) control;
            return (list.getLeft() + list.getRight()) / 2;
        }
        Widget widget = (Widget) control;
        return widget.x + widget.getWidth() / 2;
    }

    private static int centerY(IGuiEventListener control) {
        if (control instanceof AbstractList) {
            AbstractList<?> list = (AbstractList<?>) control;
            return (list.getTop() + list.getBottom()) / 2;
        }
        Widget widget = (Widget) control;
        return widget.y + widget.getHeight() / 2;
    }
}
