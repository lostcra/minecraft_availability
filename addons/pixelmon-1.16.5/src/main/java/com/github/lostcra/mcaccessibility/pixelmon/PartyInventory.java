package com.github.lostcra.mcaccessibility.pixelmon;

import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility.Control;
import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility.Section;
import com.pixelmonmod.pixelmon.api.storage.PartyStorage;
import com.pixelmonmod.pixelmon.api.storage.StoragePosition;
import com.pixelmonmod.pixelmon.client.gui.inventory.InventoryPixelmon;
import com.pixelmonmod.pixelmon.client.gui.inventory.InventoryPixelmonBase;
import com.pixelmonmod.pixelmon.client.gui.inventory.CreativeInventoryExtendedScreen;
import com.pixelmonmod.pixelmon.client.gui.inventory.InventoryPixelmonExtendedScreen;
import com.pixelmonmod.pixelmon.client.gui.inventory.SlotInventoryPixelmon;
import com.pixelmonmod.pixelmon.client.gui.pokechecker.PokeCheckerScreen;
import com.pixelmonmod.pixelmon.client.storage.ClientStorageManager;
import com.pixelmonmod.pixelmon.client.gui.daycare.DayCareScreen;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.items.HeldItem;
import net.minecraft.item.ItemStack;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import org.lwjgl.glfw.GLFW;

final class PartyInventory {
    private PartyInventory() {}

    static List<Section> sections(ContainerScreen<?> inventory) {
        if (!(inventory instanceof InventoryPixelmonBase) || ClientStorageManager.party == null) return Collections.emptyList();
        List<Control> controls = new ArrayList<>();
        InventoryPixelmon<?> drawer = partyDrawer(inventory);
        SlotInventoryPixelmon[] positions = NativeScreens.get(Fields.PARTY_SLOTS, drawer);
        for (int i = 0; i < PartyStorage.MAX_PARTY; i++) {
            if (ClientStorageManager.party.get(i) == null) continue;
            int index = i;
            Runnable activate = () -> {
                if (ClientStorageManager.party != null && ClientStorageManager.party.get(index) != null) {
                    Minecraft.getInstance().setScreen(new PokeCheckerScreen(ClientStorageManager.party,
                            new StoragePosition(-1, index), inventory));
                }
            };
            Rectangle bounds = partyBounds(inventory, positions, i);
            Runnable select = inventory instanceof DayCareScreen && positions != null && i < positions.length && positions[i] != null
                    ? () -> MachineNavigation.click(inventory, bounds) : activate;
            boolean equipment = !(inventory instanceof DayCareScreen) && positions != null && i < positions.length
                    && positions[i] != null && !ClientStorageManager.party.get(i).isEgg();
            controls.add(new Control("party." + i, bounds,
                    () -> read(index, false) + (equipment ? ". " + held(index) + ". " + PixelmonText.tr("party.equip") : ""),
                    () -> read(index, true), select, activate,
                    key -> {
                        if (!equipment || key != GLFW.GLFW_KEY_SPACE) return false;
                        exchange(drawer, positions[index], index);
                        return true;
                    }));
        }
        return Collections.singletonList(new Section("pixelmon.party", PixelmonText.tr("party.title"), GLFW.GLFW_KEY_P, controls));
    }

    private static String read(int index, boolean details) {
        return PixelmonText.tr("party.slot", index + 1, PixelmonText.pokemon(
                ClientStorageManager.party == null ? null : ClientStorageManager.party.get(index), details));
    }

    private static String held(int index) {
        return PixelmonText.tr("pokemon.held", PixelmonText.item(ClientStorageManager.party.get(index).getHeldItem()));
    }

    private static void exchange(InventoryPixelmon<?> drawer, SlotInventoryPixelmon slot, int index) {
        Pokemon pokemon = ClientStorageManager.party.get(index);
        ItemStack cursor = Minecraft.getInstance().player.inventory.getCarried();
        if (!cursor.isEmpty() && !(cursor.getItem() instanceof HeldItem)) {
            PixelmonText.say(PixelmonText.tr("party.invalid"), true);
            return;
        }
        ItemStack before = pokemon.getHeldItem().copy();
        Rectangle area = slot.getHeldItemBounds();
        // Let Pixelmon handle cooldowns, creative mode, stack splitting and server sync.
        drawer.mouseClicked(area.getCenterX(), area.getCenterY(), 0);
        String result = ItemStack.matches(before, pokemon.getHeldItem()) ? PixelmonText.tr("party.unchanged") : held(index);
        PixelmonText.say(result, true);
    }

    private static InventoryPixelmon<?> partyDrawer(ContainerScreen<?> inventory) {
        Field field = inventory instanceof CreativeInventoryExtendedScreen ? Fields.CREATIVE
                : inventory instanceof InventoryPixelmonExtendedScreen ? Fields.SURVIVAL
                : inventory instanceof DayCareScreen ? Fields.DAYCARE : null;
        return NativeScreens.get(field, inventory);
    }

    private static Rectangle partyBounds(ContainerScreen<?> inventory, SlotInventoryPixelmon[] positions, int index) {
        SlotInventoryPixelmon position = positions != null && index < positions.length ? positions[index] : null;
        return position == null ? new Rectangle(inventory.getGuiLeft() - 22,
                inventory.height / 2 - 75 + index * 18, 16, 16) : position.getBounds();
    }

    private static final class Fields {
        private static final Field DAYCARE = NativeScreens.field(DayCareScreen.class, "inventory");
        private static final Field SURVIVAL = NativeScreens.field(InventoryPixelmonExtendedScreen.class, "inventory");
        private static final Field CREATIVE = NativeScreens.field(CreativeInventoryExtendedScreen.class, "inventory");
        private static final Field PARTY_SLOTS = NativeScreens.field(InventoryPixelmon.class, "pixelmonSlots");
    }

}
