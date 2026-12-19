package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.WorkstationOptions;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class MixinMultiPlayerGameMode {
    @Inject(method = "handleInventoryButtonClick", at = @At("HEAD"))
    private void beforeInventoryButtonClick(int menuId, int buttonId, CallbackInfo ci) {
        WorkstationOptions.beginEnchantment(menuId);
    }
}
