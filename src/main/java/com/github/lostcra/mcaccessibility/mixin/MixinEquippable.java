package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.HeldItemNarration;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Equippable.class)
public abstract class MixinEquippable {
    @Shadow public abstract EquipmentSlot slot();

    @Inject(method = "swapWithEquipmentSlot", at = @At("RETURN"))
    private void onEquip(ItemStack stack, Player player, CallbackInfoReturnable<InteractionResult> cir) {
        if (player instanceof LocalPlayer localPlayer && cir.getReturnValue().consumesAction()) {
            HeldItemNarration.onRightClickEquip(localPlayer, slot());
        }
    }
}
