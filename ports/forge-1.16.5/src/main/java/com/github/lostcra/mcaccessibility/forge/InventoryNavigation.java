package com.github.lostcra.mcaccessibility.forge;

import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility.Control;
import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility.Section;
import com.github.lostcra.mcaccessibility.navigation.InventorySections;
import com.github.lostcra.mcaccessibility.navigation.SlotNavigation;
import com.mojang.blaze3d.matrix.MatrixStack;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.IGuiEventListener;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

final class InventoryNavigation {
    private ContainerScreen<?> inventory;
    private final Map<String, String> selection = new HashMap<>();
    private String sectionId;
    private Control highlighted;
    private boolean reading;

    void update(Screen screen) {
        if (screen instanceof ContainerScreen && inventory != screen) {
            inventory = (ContainerScreen<?>) screen;
            selection.clear();
            sectionId = null;
            highlighted = null;
            reading = ForgeSpeech.config().isKeyboardInventoryNav();
        } else if (screen == null) {
            inventory = null;
            highlighted = null;
        }
    }

    boolean focused(Screen screen) {
        return reading && inventory == screen && highlighted != null;
    }

    boolean key(Screen screen, int key, int modifiers) {
        if (!(screen instanceof ContainerScreen) || !ForgeSpeech.enabled() || !ForgeSpeech.config().isInventoryNarrationEnabled()) return false;
        update(screen);
        int chord = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
        int command = modifiers & chord;
        if (command == chord && key == GLFW.GLFW_KEY_I) {
            reading = !reading;
            highlighted = null;
            ForgeSpeech.say(ForgeSpeech.tr(reading ? "inventory.enter" : "inventory.leave"), true);
            return true;
        }
        if (!reading || ForgeAccessibility.inventoryInputCaptured(inventory)) return false;
        boolean repeat = key == GLFW.GLFW_KEY_R && (command == 0 || command == chord);
        if (!repeat && command != 0) return false;
        if (screen.getFocused() instanceof TextFieldWidget && key != GLFW.GLFW_KEY_TAB && command == 0) return false;
        int x = key == GLFW.GLFW_KEY_LEFT ? -1 : key == GLFW.GLFW_KEY_RIGHT ? 1 : 0;
        int y = key == GLFW.GLFW_KEY_UP ? -1 : key == GLFW.GLFW_KEY_DOWN ? 1 : 0;
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        List<Section> sections = sections();
        if (sections.isEmpty()) return false;
        int index = 0;
        for (int i = 0; i < sections.size(); i++) {
            if (sections.get(i).id.equals(sectionId)) index = i;
        }
        Section section = sections.get(index);
        for (Section candidate : sections) {
            if (candidate.shortcut < 0 || candidate.shortcut != key) continue;
            Control choice = selected(candidate);
            if (candidate.id.equals(sectionId)) choice.activate.run();
            else select(candidate, choice, true, false);
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB) {
            if (screen.getFocused() instanceof TextFieldWidget) {
                ((TextFieldWidget) screen.getFocused()).setFocus(false);
                screen.setFocused(null);
            }
            int step = (modifiers & GLFW.GLFW_MOD_SHIFT) == 0 ? 1 : -1;
            int next = sectionId == null ? (step == 1 ? 0 : sections.size() - 1) : Math.floorMod(index + step, sections.size());
            Section target = sections.get(next);
            select(target, selected(target), true, false);
            return true;
        }
        Control control = selected(section);
        if (section.id.equals(sectionId) && modifiers == 0) {
            if (control.key.test(key)) return true;
            if (section.sectionKey.test(key)) {
                if (Minecraft.getInstance().screen != inventory) return true;
                for (Section available : sections()) {
                    if (available.id.equals(sectionId)) {
                        select(available, selected(available), true, false);
                        return true;
                    }
                }
                highlighted = null;
                return true;
            }
            if (control.id.startsWith("slot.")) {
                int slotIndex = Integer.parseInt(control.id.substring("slot.".length()));
                ItemStack stack = inventory.getMenu().getSlot(slotIndex).getItem();
                if (!stack.isEmpty() && ForgeAccessibility.inventoryItemKey(stack, key, modifiers)) return true;
            }
        }
        if (repeat) select(section, control, true, true);
        else if (x != 0 || y != 0) {
            Control next = sectionId == null ? control : SlotNavigation.findNeighbor(section.controls,
                    control, x, y, true, target -> (int) target.bounds.getCenterX(), target -> (int) target.bounds.getCenterY());
            select(section, next == null ? control : next, sectionId == null, false);
        } else if (enter || key == GLFW.GLFW_KEY_SPACE) {
            if (!section.id.equals(sectionId)) return false;
            (enter ? control.activate : control.alternate).run();
            if (Minecraft.getInstance().screen == inventory) {
                for (Section available : sections()) {
                    if (available.id.equals(section.id)) {
                        select(available, selected(available), false, true);
                        return true;
                    }
                }
                highlighted = null;
            }
        } else return false;
        return true;
    }

    void draw(Screen screen, MatrixStack matrices) {
        if (!ForgeSpeech.enabled() || !focused(screen)) return;
        Rectangle box = highlighted.bounds;
        if (!box.isEmpty()) ForgeUi.outline(matrices, box.x, box.y, box.width, box.height);
    }

    private Control selected(Section section) {
        for (Control control : section.controls) {
            if (control.id.equals(selection.get(section.id))) return control;
        }
        return section.controls.get(0);
    }

    private void select(Section section, Control control, boolean announceSection, boolean details) {
        sectionId = section.id;
        selection.put(section.id, control.id);
        highlighted = control;
        String label = (details ? control.details : control.label).get();
        ForgeSpeech.say(announceSection ? section.label + ". " + label : label, true);
    }

    private List<Section> sections() {
        Map<InventorySections.Section, List<Control>> groups = new EnumMap<>(InventorySections.Section.class);
        for (Slot slot : inventory.getMenu().slots) {
            if (!slot.isActive() || slot.x < 0 || slot.y < 0) continue;
            InventorySections.Section section = inventory instanceof InventoryScreen
                    ? InventorySections.playerSlot(slot.index)
                    : playerSection(slot);
            Rectangle bounds = new Rectangle(inventory.getGuiLeft() + slot.x, inventory.getGuiTop() + slot.y, 16, 16);
            groups.computeIfAbsent(section, unused -> new ArrayList<>()).add(new Control("slot." + slot.index, bounds,
                    () -> readSlot(slot, section, false), () -> readSlot(slot, section, true),
                    () -> click(bounds, 0), () -> click(bounds, 1)));
        }
        List<Control> controls = new ArrayList<>();
        for (IGuiEventListener element : inventory.children()) {
            if (!(element instanceof Widget)) continue;
            Widget widget = (Widget) element;
            if (!widget.active || !widget.visible || widget instanceof TextFieldWidget) continue;
            Rectangle bounds = new Rectangle(widget.x, widget.y, widget.getWidth(), widget.getHeight());
            String nominal = widget.getMessage().getString();
            boolean recipe = ForgeRecipeControls.isToggle(widget);
            if (recipe || !nominal.isEmpty()) {
                List<Control> group = recipe ? groups.computeIfAbsent(InventorySections.Section.RECIPES, unused -> new ArrayList<>()) : controls;
                addWidget(group, widget, recipe ? ForgeSpeech.tr("inventory.recipe_toggle") : nominal, 0);
            }
        }
        if (!controls.isEmpty()) groups.put(InventorySections.Section.CONTROLS, controls);
        ForgeRecipeControls.add(inventory, groups, this::click);
        List<Section> result = new ArrayList<>();
        for (Map.Entry<InventorySections.Section, List<Control>> group : groups.entrySet()) {
            if (group.getValue().isEmpty()) continue;
            String name = group.getKey().name().toLowerCase(java.util.Locale.ROOT);
            result.add(new Section(name, ForgeSpeech.tr("inventory.section." + name), -1, group.getValue()));
        }
        for (Section section : ForgeAccessibility.sections(inventory)) {
            if (!section.controls.isEmpty()) result.add(section);
        }
        return result;
    }

    private static InventorySections.Section playerSection(Slot slot) {
        if (!(slot.container instanceof PlayerInventory)) return InventorySections.Section.CONTAINER;
        if (PlayerInventory.isHotbarSlot(slot.getSlotIndex())) return InventorySections.Section.HOTBAR;
        return InventorySections.Section.ITEMS;
    }

    private void addWidget(List<Control> group, Widget widget, String label, int button) {
        Rectangle bounds = new Rectangle(widget.x, widget.y, widget.getWidth(), widget.getHeight());
        group.add(new Control("widget." + group.size(), bounds, () -> label, () -> label,
                () -> click(bounds, button), () -> click(bounds, button)));
    }

    private void click(Rectangle bounds, int button) {
        Screen screen = inventory;
        screen.mouseClicked(bounds.getCenterX(), bounds.getCenterY(), button);
        if (screen == Minecraft.getInstance().screen) screen.mouseReleased(bounds.getCenterX(), bounds.getCenterY(), button);
    }

    private String readSlot(Slot slot, InventorySections.Section section, boolean includeCarried) {
        ItemStack stack = slot.getItem();
        String item = ForgeSpeech.item(stack, !stack.isEmpty() && ForgeSpeech.config().isDetailedTooltips()
                ? inventory.getTooltipFromItem(stack) : Collections.emptyList());
        String result = section == InventorySections.Section.HOTBAR
                ? I18n.get("mcaccessibility.inventory.hotbar_slot", slot.getSlotIndex() + 1) + ". " + item
                : ForgeSpeech.tr("inventory.slot", slot.index + 1, item);
        String role = ForgeAccessibility.slotLabel(inventory, slot);
        if (!role.isEmpty()) result = role + ". " + result;
        if (includeCarried && Minecraft.getInstance().player != null) {
            ItemStack carried = Minecraft.getInstance().player.inventory.getCarried();
            if (!carried.isEmpty()) result += ". " + ForgeSpeech.tr("inventory.carried", ForgeSpeech.item(carried));
        }
        return result;
    }
}
