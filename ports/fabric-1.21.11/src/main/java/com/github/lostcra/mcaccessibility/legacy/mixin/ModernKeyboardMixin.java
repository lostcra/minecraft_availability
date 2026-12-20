package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.compat.CompatSpeech;
import com.github.lostcra.mcaccessibility.legacy.ContainerInput;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
class ModernKeyboardMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void handleKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (window != minecraft.getWindow().handle() || action != GLFW.GLFW_PRESS) return;
        int shortcuts = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
        int key = event.key();
        int modifiers = event.modifiers();
        if ((modifiers & shortcuts) == shortcuts) {
            if (key == GLFW.GLFW_KEY_A) {
                CompatSpeech.toggle();
                ci.cancel();
                return;
            }
            if (key == GLFW.GLFW_KEY_C) {
                CompatSpeech.toggleChat();
                ci.cancel();
                return;
            }
        }
        if (CompatSpeech.isEnabled() && minecraft.screen instanceof ContainerInput input
                && !(minecraft.screen instanceof CreativeModeInventoryScreen) && input.mcaccess$handleKey(key, modifiers)) {
            ci.cancel();
        }
    }
}
