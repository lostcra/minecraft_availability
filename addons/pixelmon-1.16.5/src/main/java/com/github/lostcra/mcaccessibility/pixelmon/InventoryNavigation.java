package com.github.lostcra.mcaccessibility.pixelmon;

import com.github.lostcra.mcaccessibility.navigation.SlotNavigation;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.storage.PartyStorage;
import com.pixelmonmod.pixelmon.api.storage.StoragePosition;
import com.pixelmonmod.pixelmon.client.gui.inventory.InventoryPixelmon;
import com.pixelmonmod.pixelmon.client.gui.inventory.InventoryPixelmonBase;
import com.pixelmonmod.pixelmon.client.gui.inventory.CreativeInventoryExtendedScreen;
import com.pixelmonmod.pixelmon.client.gui.inventory.InventoryPixelmonExtendedScreen;
import com.pixelmonmod.pixelmon.client.gui.inventory.SlotInventoryPixelmon;
import com.pixelmonmod.pixelmon.client.gui.pokechecker.PokeCheckerScreen;
import com.pixelmonmod.pixelmon.client.storage.ClientStorageManager;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

final class InventoryNavigation {
    private ContainerScreen<?> inventory;
    private Slot slot;
    private int partyIndex = -1;
    private boolean reading;

    void update(Screen screen) {
        if (screen instanceof ContainerScreen && inventory != screen) {
            inventory = (ContainerScreen<?>) screen;
            slot = null;
            partyIndex = -1;
            reading = true;
        } else if (screen == null) {
            inventory = null;
            slot = null;
            partyIndex = -1;
        }
    }

    boolean focused(Screen screen) {
        return reading && inventory == screen && (slot != null || partyIndex >= 0);
    }

    boolean key(Screen screen, int key, int modifiers) {
        if (!(screen instanceof ContainerScreen) || !PixelmonText.enabled()) return false;
        update(screen);
        int chord = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
        if ((modifiers & chord) == chord && key == GLFW.GLFW_KEY_I) {
            reading = !reading;
            if (reading) {
                List<Target> targets = targets();
                Target focus = current(targets);
                if (focus == null && !targets.isEmpty()) focus = targets.get(0);
                if (focus != null) select(focus, true);
                else PixelmonText.say(PixelmonText.tr("inventory.empty"), true);
            } else {
                PixelmonText.say(PixelmonText.tr("inventory.leave"), true);
            }
            return true;
        }
        boolean repeat = key == GLFW.GLFW_KEY_R && ((modifiers & chord) == 0 || (modifiers & chord) == chord);
        if (!reading || (!repeat && (modifiers & chord) != 0)) return false;
        if (screen.getFocused() instanceof TextFieldWidget && (modifiers & chord) != chord) return false;
        boolean partyShortcut = key == GLFW.GLFW_KEY_P && screen instanceof InventoryPixelmonBase;
        int x = key == GLFW.GLFW_KEY_LEFT ? -1 : key == GLFW.GLFW_KEY_RIGHT ? 1 : 0;
        int y = key == GLFW.GLFW_KEY_UP ? -1 : key == GLFW.GLFW_KEY_DOWN ? 1 : 0;
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        if (!partyShortcut && !repeat && !enter && key != GLFW.GLFW_KEY_SPACE && key != GLFW.GLFW_KEY_TAB
                && x == 0 && y == 0) return false;
        List<Target> targets = targets();
        if (targets.isEmpty() && !partyShortcut) return false;
        Target focused = current(targets);
        if (partyShortcut) {
            if (focused != null && focused.partyIndex >= 0) {
                openCard(focused);
                return true;
            }
            for (Target target : targets) {
                if (target.partyIndex >= 0) {
                    select(target, false);
                    return true;
                }
            }
            PixelmonText.say(PixelmonText.tr(ClientStorageManager.party == null ? "party.unavailable" : "party.none"), true);
        } else if (repeat) {
            select(focused == null ? targets.get(0) : focused, true);
        } else if (key == GLFW.GLFW_KEY_TAB) {
            int step = (modifiers & GLFW.GLFW_MOD_SHIFT) == 0 ? 1 : -1;
            int index = focused == null ? (step == 1 ? 0 : targets.size() - 1)
                    : Math.floorMod(targets.indexOf(focused) + step, targets.size());
            select(targets.get(index), false);
        } else if (enter || key == GLFW.GLFW_KEY_SPACE) {
            if (focused == null) return false;
            if (focused.partyIndex >= 0) {
                openCard(focused);
            } else {
                int button = enter ? 0 : 1;
                inventory.mouseClicked(focused.centerX(), focused.centerY(), button);
                inventory.mouseReleased(focused.centerX(), focused.centerY(), button);
                if (Minecraft.getInstance().screen == inventory) select(focused, true);
            }
        } else {
            Target next = focused == null ? targets.get(0)
                    : SlotNavigation.findNeighbor(targets, focused, x, y, true, Target::centerX, Target::centerY);
            select(next == null ? focused : next, false);
        }
        return true;
    }

    void draw(Screen screen, MatrixStack pose) {
        if (!PixelmonText.enabled() || !focused(screen)) return;
        if (slot != null && (!slot.isActive() || !inventory.getMenu().slots.contains(slot))) return;
        if (slot == null && (ClientStorageManager.party == null || ClientStorageManager.party.get(partyIndex) == null)) return;
        Rectangle box = slot == null ? partyBounds(partyPositions(), partyIndex) : slotBounds(slot);
        NativeScreens.outline(pose, box.x, box.y, box.width, box.height);
    }

    private void select(Target target, boolean details) {
        slot = target.slot;
        partyIndex = target.partyIndex;
        if (slot != null) {
            String text = PixelmonText.tr("inventory.slot", slot.index + 1, PixelmonText.item(slot.getItem()));
            if (details && Minecraft.getInstance().player != null) {
                ItemStack carried = Minecraft.getInstance().player.inventory.getCarried();
                if (!carried.isEmpty()) text += ". " + PixelmonText.tr("inventory.carried", PixelmonText.item(carried));
            }
            PixelmonText.say(text, true);
        } else {
            PixelmonText.say(PixelmonText.tr("party.slot", partyIndex + 1, PixelmonText.pokemon(
                    ClientStorageManager.party == null ? null : ClientStorageManager.party.get(partyIndex), details)), true);
        }
    }

    private void openCard(Target target) {
        if (ClientStorageManager.party != null && ClientStorageManager.party.get(target.partyIndex) != null) {
            Minecraft.getInstance().setScreen(new PokeCheckerScreen(ClientStorageManager.party,
                    new StoragePosition(-1, target.partyIndex), inventory));
        }
    }

    private Target current(List<Target> targets) {
        for (Target target : targets) {
            if (slot != null ? slot == target.slot : partyIndex >= 0 && partyIndex == target.partyIndex) return target;
        }
        return null;
    }

    private List<Target> targets() {
        List<Target> result = new ArrayList<>();
        for (Slot item : inventory.getMenu().slots) {
            if (item.isActive() && item.x >= 0 && item.y >= 0) result.add(new Target(item, -1, slotBounds(item)));
        }
        if (!(inventory instanceof InventoryPixelmonBase) || ClientStorageManager.party == null) return result;
        SlotInventoryPixelmon[] positions = partyPositions();
        for (int i = 0; i < PartyStorage.MAX_PARTY; i++) {
            if (ClientStorageManager.party.get(i) != null) result.add(new Target(null, i, partyBounds(positions, i)));
        }
        return result;
    }

    private Rectangle slotBounds(Slot item) {
        return new Rectangle(inventory.getGuiLeft() + item.x, inventory.getGuiTop() + item.y, 16, 16);
    }

    private SlotInventoryPixelmon[] partyPositions() {
        Field field = inventory instanceof CreativeInventoryExtendedScreen ? Fields.CREATIVE
                : inventory instanceof InventoryPixelmonExtendedScreen ? Fields.SURVIVAL : null;
        InventoryPixelmon<?> drawer = NativeScreens.get(field, inventory);
        return drawer == null ? null : NativeScreens.get(Fields.PARTY_SLOTS, drawer);
    }

    private Rectangle partyBounds(SlotInventoryPixelmon[] positions, int index) {
        SlotInventoryPixelmon position = positions != null && index < positions.length ? positions[index] : null;
        return position == null ? new Rectangle(inventory.getGuiLeft() - 22,
                inventory.height / 2 - 75 + index * 18, 16, 16) : position.getBounds();
    }

    private static final class Fields {
        private static final Field SURVIVAL = NativeScreens.field(InventoryPixelmonExtendedScreen.class, "inventory");
        private static final Field CREATIVE = NativeScreens.field(CreativeInventoryExtendedScreen.class, "inventory");
        private static final Field PARTY_SLOTS = NativeScreens.field(InventoryPixelmon.class, "pixelmonSlots");
    }

    private static final class Target {
        final Slot slot;
        final int partyIndex;
        final Rectangle bounds;

        Target(Slot slot, int partyIndex, Rectangle bounds) {
            this.slot = slot;
            this.partyIndex = partyIndex;
            this.bounds = bounds;
        }

        int centerX() { return bounds.x + bounds.width / 2; }
        int centerY() { return bounds.y + bounds.height / 2; }
    }
}
