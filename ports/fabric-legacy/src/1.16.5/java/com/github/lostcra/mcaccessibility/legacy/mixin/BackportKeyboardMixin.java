package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import com.github.lostcra.mcaccessibility.legacy.LegacyDebugNarration;
import com.github.lostcra.mcaccessibility.legacy.LegacySettingsScreen;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import com.github.lostcra.mcaccessibility.legacy.LegacyRecipeNavigation;
import com.github.lostcra.mcaccessibility.legacy.LegacyOptionsNavigation;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.resources.language.I18n;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyboardHandler.class, priority = 1100)
class BackportKeyboardMixin {
    @Shadow @Final private Minecraft minecraft;
    @Unique private int mcaccess$shift = GLFW.GLFW_KEY_UNKNOWN;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void shortcuts(long window, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
        if (window != minecraft.getWindow().getWindow()) return;
        if (action == GLFW.GLFW_RELEASE && key == mcaccess$shift) {
            mcaccess$shift = GLFW.GLFW_KEY_UNKNOWN;
            if (LegacyRecipeNavigation.enter(minecraft.screen)) ci.cancel();
        }
        if (action != GLFW.GLFW_PRESS) return;
        boolean shift = key == GLFW.GLFW_KEY_LEFT_SHIFT || key == GLFW.GLFW_KEY_RIGHT_SHIFT;
        mcaccess$shift = shift && (modifiers & ~GLFW.GLFW_MOD_SHIFT) == 0 ? key : GLFW.GLFW_KEY_UNKNOWN;
        boolean control = key == GLFW.GLFW_KEY_LEFT_CONTROL || key == GLFW.GLFW_KEY_RIGHT_CONTROL;
        if (control || (LegacySpeech.isEnabled() && AccessibilityConfig.get().isInterruptOnKeyPress())) LegacySpeech.stop();
        int shortcut = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
        if ((modifiers & shortcut) != shortcut) {
            if (LegacyOptionsNavigation.key(minecraft.screen, key, scanCode, modifiers)) ci.cancel();
            return;
        }
        if (key == GLFW.GLFW_KEY_S) {
            minecraft.setScreen(new LegacySettingsScreen(minecraft.screen));
            ci.cancel();
        } else if (key == GLFW.GLFW_KEY_F && LegacyDebugNarration.read(minecraft)) {
            ci.cancel();
        } else if (key == GLFW.GLFW_KEY_R) {
            if (minecraft.screen instanceof AdvancementsScreen && minecraft.screen.keyPressed(key, scanCode, modifiers)) {
                ci.cancel();
            } else if (LegacyAccessibility.narrateScreen(minecraft.screen, true)) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "keyPress", at = @At("RETURN"))
    private void debugOverlay(long window, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
        if (window != minecraft.getWindow().getWindow() || action != GLFW.GLFW_RELEASE || key != GLFW.GLFW_KEY_F3
                || minecraft.screen != null || minecraft.player == null || !AccessibilityConfig.get().isF3NarrationEnabled()) return;
        if (minecraft.options.renderDebug) LegacyDebugNarration.read(minecraft);
        else LegacySpeech.speak(I18n.get("mcaccessibility.f3.closed"));
    }
}
