package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.legacy.mixin.AnvilNameAccessor;
import com.github.lostcra.mcaccessibility.legacy.mixin.SlotAccessor;
import com.github.lostcra.mcaccessibility.legacy.LegacyRecipeNavigation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

public final class LegacyInventoryNavigator {
    private final AbstractContainerScreen<?> screen;
    private final BooleanSupplier speechEnabled;
    private final Consumer<String> speak;
    private final BiConsumer<EditBox, Boolean> setEditFocus;
    private final Function<Slot, String> slotDetails;
    private final Slot[] selections = new Slot[4];
    private int group;
    private boolean wasEditing;

    public LegacyInventoryNavigator(AbstractContainerScreen<?> screen, BooleanSupplier speechEnabled,
                                    Consumer<String> speak, BiConsumer<EditBox, Boolean> setEditFocus) {
        this(screen, speechEnabled, speak, setEditFocus, slot -> "");
    }

    public LegacyInventoryNavigator(AbstractContainerScreen<?> screen, BooleanSupplier speechEnabled,
                                    Consumer<String> speak, BiConsumer<EditBox, Boolean> setEditFocus,
                                    Function<Slot, String> slotDetails) {
        this.screen = screen;
        this.speechEnabled = speechEnabled;
        this.speak = speak;
        this.setEditFocus = setEditFocus;
        this.slotDetails = slotDetails;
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
        if (!speechEnabled.getAsBoolean() || screen.getFocused() instanceof EditBox) return null;
        Slot slot = selections[group];
        return slot != null && slot.isActive() && screen.getMenu().slots.contains(slot) ? slot : null;
    }

    public boolean keyPressed(int key, int modifiers) {
        if (!speechEnabled.getAsBoolean()) return false;
        if (key == GLFW.GLFW_KEY_TAB) {
            if (screen.getFocused() instanceof EditBox && !(screen instanceof AnvilScreen)) return false;
            cycle((modifiers & GLFW.GLFW_MOD_SHIFT) == 0 ? 1 : -1);
            return true;
        }
        if (screen.getFocused() instanceof EditBox) return false;
        switch (key) {
            case GLFW.GLFW_KEY_LEFT: return move(-1, 0);
            case GLFW.GLFW_KEY_RIGHT: return move(1, 0);
            case GLFW.GLFW_KEY_UP: return move(0, -1);
            case GLFW.GLFW_KEY_DOWN: return move(0, 1);
            case GLFW.GLFW_KEY_R:
                announce(selection());
                return true;
            default: return false;
        }
    }

    public ClickType clickType(int key, int modifiers) {
        if (selection() == null || (key != GLFW.GLFW_KEY_SPACE && key != GLFW.GLFW_KEY_ENTER && key != GLFW.GLFW_KEY_KP_ENTER)) return null;
        return (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? ClickType.QUICK_MOVE : ClickType.PICKUP;
    }

    private void cycle(int direction) {
        if (screen instanceof InventoryScreen) {
            List<List<Slot>> groups = groups();
            int next = group + direction;
            if (next < 0 || next >= groups.size()) {
                if (LegacyRecipeNavigation.enter(screen, direction > 0)) {
                    group = direction > 0 ? 0 : groups.size() - 1;
                    return;
                }
                next = Math.floorMod(next, groups.size());
            }
            selectGroup(groups, next);
            return;
        }
        EditBox name = screen instanceof AnvilScreen ? ((AnvilNameAccessor) screen).mcaccess$getName() : null;
        boolean editing = name != null && name.isFocused();
        if (editing) {
            name.setCanLoseFocus(true);
            setEditFocus.accept(name, false);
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
                setEditFocus.accept(name, true);
                screen.setFocused(name);
                wasEditing = true;
                speak.accept(I18n.get("mcaccessibility.workstation.slot.anvil_name") + ". " + name.getValue());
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
        if (screen instanceof InventoryScreen) {
            String[] sections = {"items", "hotbar", "crafting", "equipment"};
            announce(selections[group], I18n.get("mcaccessibility.forge.inventory.section." + sections[group]) + ". ");
            return;
        }
        announce(selections[group]);
    }

    public void announce(Slot slot) {
        announce(slot, "");
    }

    private void announce(Slot slot, String prefix) {
        if (slot == null) return;
        int index = ((SlotAccessor) slot).mcaccess$getContainerSlot();
        String label;
        int labelGroup = screen instanceof InventoryScreen ? (group == 1 ? 2 : 0) : group;
        switch (labelGroup) {
            case 1:
                label = I18n.get("mcaccessibility.inventory.grid_slot", index / 9, index % 9 + 1);
                break;
            case 2:
                label = I18n.get("mcaccessibility.inventory.hotbar_slot", index + 1);
                break;
            default:
                label = I18n.get("mcaccessibility.inventory.slot", slot.index + 1);
                break;
        }
        String contents = slot.hasItem() ? slot.getItem().getHoverName().getString()
                : I18n.get("mcaccessibility.inventory.empty");
        if (slot.hasItem() && slot.getItem().getCount() > 1) {
            contents += ", " + I18n.get("mcaccessibility.inventory.count", slot.getItem().getCount());
        }
        speak.accept(prefix + label + ". " + contents + slotDetails.apply(slot));
    }

    private List<List<Slot>> groups() {
        List<Slot> container = new ArrayList<>();
        List<Slot> inventory = new ArrayList<>();
        List<Slot> hotbar = new ArrayList<>();
        List<Slot> crafting = new ArrayList<>();
        List<Slot> equipment = new ArrayList<>();
        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive() || slot.x < 0 || slot.y < 0) continue;
            if (screen instanceof InventoryScreen) {
                switch (InventorySections.playerSlot(slot.index)) {
                    case ITEMS: inventory.add(slot); break;
                    case HOTBAR: hotbar.add(slot); break;
                    case CRAFTING: crafting.add(slot); break;
                    case EQUIPMENT: equipment.add(slot); break;
                    default: break;
                }
            } else if (!(slot.container instanceof Inventory)) {
                container.add(slot);
            } else if (Inventory.isHotbarSlot(((SlotAccessor) slot).mcaccess$getContainerSlot())) {
                hotbar.add(slot);
            } else {
                inventory.add(slot);
            }
        }
        Comparator<Slot> positions = Comparator.comparingInt((Slot slot) -> slot.y).thenComparingInt(slot -> slot.x);
        container.sort(positions);
        inventory.sort(positions);
        hotbar.sort(positions);
        if (screen instanceof InventoryScreen) {
            crafting.sort(positions);
            equipment.sort(positions);
            return Arrays.asList(inventory, hotbar, crafting, equipment);
        }
        return Arrays.asList(container, inventory, hotbar);
    }
}
