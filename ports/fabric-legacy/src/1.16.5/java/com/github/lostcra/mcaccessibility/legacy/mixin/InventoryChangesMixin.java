package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class InventoryChangesMixin {
    @Unique private LocalPlayer mcaccess$previousPlayer;
    @Unique private int mcaccess$selected;
    @Unique private ItemStack mcaccess$mainHand = ItemStack.EMPTY;
    @Unique private ItemStack mcaccess$offHand = ItemStack.EMPTY;
    @Unique private final ItemStack[] mcaccess$armor = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};

    @Inject(method = "tick", at = @At("RETURN"))
    private void narrateEquipmentChanges(CallbackInfo ci) {
        Minecraft client = (Minecraft) (Object) this;
        LocalPlayer player = client.player;
        boolean tracking = player != null && LegacySpeech.isEnabled() && AccessibilityConfig.get().isHeldItemNarrationEnabled();
        if (!tracking) {
            mcaccess$previousPlayer = null;
            return;
        }
        boolean samePlayer = player == mcaccess$previousPlayer;
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        List<String> changes = new ArrayList<>();
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        if (samePlayer && (mcaccess$selected != player.inventory.selected || !sameItem(mcaccess$mainHand, main))) {
            changes.add(hand(main, right));
        }
        if (samePlayer && !sameItem(mcaccess$offHand, off)) changes.add(hand(off, !right));
        if (!samePlayer || !sameItem(mcaccess$mainHand, main)) mcaccess$mainHand = main.copy();
        if (!samePlayer || !sameItem(mcaccess$offHand, off)) mcaccess$offHand = off.copy();
        mcaccess$selected = player.inventory.selected;
        mcaccess$previousPlayer = player;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) continue;
            int index = slot.getIndex();
            ItemStack equipped = player.getItemBySlot(slot);
            if (!samePlayer || !sameItem(mcaccess$armor[index], equipped)) {
                mcaccess$armor[index] = equipped.copy();
                if (samePlayer && !equipped.isEmpty()) {
                    changes.add(I18n.get("mcaccessibility.held_item.equipped", equipped.getHoverName().getString()));
                }
            }
        }
        if (!changes.isEmpty()) LegacySpeech.speak(String.join(". ", changes), false);
    }

    @Unique
    private static String hand(ItemStack stack, boolean right) {
        String item = stack.isEmpty() ? I18n.get("mcaccessibility.forge.empty")
                : stack.getHoverName().getString() + ". " + I18n.get("mcaccessibility.inventory.count", stack.getCount());
        return I18n.get("mcaccessibility.held_item." + (right ? "right" : "left"), item);
    }

    @Unique
    private static boolean sameItem(ItemStack first, ItemStack second) {
        return first.getItem() == second.getItem() && first.isEmpty() == second.isEmpty()
                && first.getHoverName().getString().equals(second.getHoverName().getString());
    }
}
