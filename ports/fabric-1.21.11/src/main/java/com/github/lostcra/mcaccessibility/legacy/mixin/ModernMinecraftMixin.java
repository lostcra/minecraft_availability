package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.compat.CompatSpeech;
import com.github.lostcra.mcaccessibility.legacy.ContainerInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
class ModernMinecraftMixin {
    @Inject(method = "setScreen", at = @At("RETURN"))
    private void announceScreen(Screen next, CallbackInfo ci) {
        Screen current = ((Minecraft) (Object) this).screen;
        if (current == null || !CompatSpeech.isEnabled()) return;
        if (current instanceof ContainerInput input && !(current instanceof CreativeModeInventoryScreen)) {
            input.mcaccess$startNavigation();
        } else {
            CompatSpeech.speak(current.getTitle().getString());
        }
    }
}
