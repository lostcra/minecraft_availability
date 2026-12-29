package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.chat.NarratorChatListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NarratorChatListener.class)
abstract class VanillaNarrationMixin {
    @Inject(method = "sayNow", at = @At("HEAD"), cancellable = true)
    private void readMenuSelection(String text, CallbackInfo ci) {
        if (Minecraft.getInstance().screen == null || !LegacyAccessibility.enabled(NarrationFeature.SCREEN)) return;
        LegacyAccessibility.vanillaNarration(text);
        ci.cancel();
    }
}
