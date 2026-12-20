package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.legacy.ContainerInput;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
class KeyboardHandlerMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void keyPressed(long window, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
        if (window != minecraft.getWindow().getWindow() || action != GLFW.GLFW_PRESS) return;
        int shortcuts = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
        if ((modifiers & shortcuts) == shortcuts) {
            if (key == GLFW.GLFW_KEY_A) {
                LegacySpeech.toggle();
                ci.cancel();
                return;
            }
            if (key == GLFW.GLFW_KEY_C) {
                LegacySpeech.toggleChat();
                ci.cancel();
                return;
            }
        }
        if (minecraft.screen instanceof ContainerInput
                && ((ContainerInput) minecraft.screen).mcaccess$handleKey(key, modifiers)) {
            ci.cancel();
        }
    }
}
