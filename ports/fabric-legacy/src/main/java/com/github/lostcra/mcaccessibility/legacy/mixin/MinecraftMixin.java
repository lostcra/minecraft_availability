package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.legacy.ContainerInput;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
class MinecraftMixin {
    @Inject(method = "setScreen", at = @At("RETURN"))
    private void announceScreen(Screen next, CallbackInfo ci) {
        if (next == null) return;
        if (next instanceof ContainerInput && LegacySpeech.isEnabled()) {
            ((ContainerInput) next).mcaccess$startNavigation();
        } else {
            LegacySpeech.speak(next.getTitle().getString());
        }
    }
}
