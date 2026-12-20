package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.legacy.mixin.AnvilNameAccessor;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

public final class LegacyInventoryNavigator {
    private final AbstractContainerScreen<?> screen;
    private final Slot[] selections = new Slot[3];
    private int group;
    private boolean wasEditing;

    public LegacyInventoryNavigator(AbstractContainerScreen<?> screen) {
        this.screen = screen;
    }

    public void start() {
        List<List<Slot>> groups = groups();
        for (int i = 0; i < groups.size(); i++) {
            if (!groups.get(i).isEmpty()) {
                selectGroup(groups, i);
                return;
            }
        }
    }

    public Slot selection() {
        if (!LegacySpeech.isEnabled() || screen.getFocused() instanceof EditBox) return null;
        Slot slot = selections[group];
        return slot != null && slot.isActive() && screen.getMenu().slots.contains(slot) ? slot : null;
    }

    public boolean keyPressed(int key, int modifiers) {
        if (!LegacySpeech.isEnabled()) return false;
        if (key == GLFW.GLFW_KEY_TAB) {
            if (screen.getFocused() instanceof EditBox && !(screen instanceof AnvilScreen)) return false;
            cycle((modifiers & GLFW.GLFW_MOD_SHIFT) == 0 ? 1 : -1);
            return true;
        }
        if (screen.getFocused() instanceof EditBox) return false;
        return switch (key) {
            case GLFW.GLFW_KEY_LEFT -> move(-1, 0);
            case GLFW.GLFW_KEY_RIGHT -> move(1, 0);
            case GLFW.GLFW_KEY_UP -> move(0, -1);
            case GLFW.GLFW_KEY_DOWN -> move(0, 1);
            case GLFW.GLFW_KEY_R -> {
                announce(selection());
                yield true;
            }
            default -> false;
        };
    }

    public ClickType clickType(int key, int modifiers) {
        if (selection() == null || (key != GLFW.GLFW_KEY_SPACE && key != GLFW.GLFW_KEY_ENTER)) return null;
        return (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? ClickType.QUICK_MOVE : ClickType.PICKUP;
    }

    private void cycle(int direction) {
        EditBox name = screen instanceof AnvilScreen anvil ? ((AnvilNameAccessor) anvil).mcaccess$getName() : null;
        boolean editing = name != null && name.isFocused();
        if (editing) {
            name.setCanLoseFocus(true);
            name.setFocus(false);
            screen.setFocused(null);
        }
        List<List<Slot>> groups = groups();
        int position = editing || wasEditing ? 1 : group == 0 ? 0 : group + 1;
        boolean nameAvailable = name != null && screen.getMenu().getSlot(0).hasItem();
        for (int step = 1; step <= 4; step++) {
            int next = Math.floorMod(position + direction * step, 4);
            if (next == 1) {
                if (!nameAvailable) continue;
                name.setCanLoseFocus(true);
                name.setFocus(true);
                screen.setFocused(name);
                wasEditing = true;
                LegacySpeech.speak(I18n.get("mcaccessibility.workstation.slot.anvil_name") + ". " + name.getValue());
                return;
            }
            int targetGroup = next == 0 ? 0 : next - 1;
            if (!groups.get(targetGroup).isEmpty()) {
                wasEditing = false;
                selectGroup(groups, targetGroup);
                return;
            }
        }
    }

    private boolean move(int x, int y) {
        List<List<Slot>> groups = groups();
        if (selection() == null) {
            start();
            return selection() != null;
        }
        Slot next = SlotNavigation.findNeighbor(groups.get(group), selections[group], x, y,
                group == 0, slot -> slot.x, slot -> slot.y);
        if (next != null) {
            selections[group] = next;
            announce(next);
        }
        return true;
    }

    private void selectGroup(List<List<Slot>> groups, int target) {
        group = target;
        List<Slot> slots = groups.get(group);
        if (!slots.contains(selections[group])) selections[group] = slots.get(0);
        announce(selections[group]);
    }

    public void announce(Slot slot) {
        if (slot == null) return;
        String label = switch (group) {
            case 1 -> I18n.get("mcaccessibility.inventory.grid_slot",
                    slot.getContainerSlot() / 9, slot.getContainerSlot() % 9 + 1);
            case 2 -> I18n.get("mcaccessibility.inventory.hotbar_slot", slot.getContainerSlot() + 1);
            default -> I18n.get("mcaccessibility.inventory.slot", slot.index + 1);
        };
        String contents = slot.hasItem() ? slot.getItem().getHoverName().getString()
                : I18n.get("mcaccessibility.inventory.empty");
        if (slot.hasItem() && slot.getItem().getCount() > 1) {
            contents += ", " + I18n.get("mcaccessibility.inventory.count", slot.getItem().getCount());
        }
        LegacySpeech.speak(label + ". " + contents);
    }

    private List<List<Slot>> groups() {
        List<Slot> container = new ArrayList<>();
        List<Slot> inventory = new ArrayList<>();
        List<Slot> hotbar = new ArrayList<>();
        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive() || slot.x < 0 || slot.y < 0) continue;
            if (!(slot.container instanceof Inventory)) {
                container.add(slot);
            } else if (Inventory.isHotbarSlot(slot.getContainerSlot())) {
                hotbar.add(slot);
            } else {
                inventory.add(slot);
            }
        }
        Comparator<Slot> positions = Comparator.comparingInt((Slot slot) -> slot.y).thenComparingInt(slot -> slot.x);
        container.sort(positions);
        inventory.sort(positions);
        hotbar.sort(positions);
        return List.of(container, inventory, hotbar);
    }
}
