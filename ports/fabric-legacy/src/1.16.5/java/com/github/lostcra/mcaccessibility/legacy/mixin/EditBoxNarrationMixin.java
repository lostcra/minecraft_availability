package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import com.github.lostcra.mcaccessibility.legacy.LegacyTextNarration;
import net.minecraft.client.gui.components.EditBox;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EditBox.class)
abstract class EditBoxNarrationMixin {
    @Unique private String mcaccess$previousText;
    @Unique private int mcaccess$previousCursor;

    @Inject(method = "setFocus", at = @At("HEAD"))
    private void narrateFocus(boolean focused, CallbackInfo ci) {
        EditBox box = (EditBox) (Object) this;
        if (focused && !box.isFocused() && LegacyAccessibility.enabled(NarrationFeature.SCREEN)) {
            String label = box.getMessage().getString();
            readLine(box, label.isEmpty() ? "" : label + ". ");
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void beforeKey(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> ci) {
        EditBox box = (EditBox) (Object) this;
        capture(box);
        if (mcaccess$previousText == null) return;
        boolean control = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        boolean alt = (modifiers & GLFW.GLFW_MOD_ALT) != 0;
        if ((key == GLFW.GLFW_KEY_R && control && !alt) || key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            readLine(box, "");
            ci.setReturnValue(true);
        }
    }

    @Inject(method = "keyPressed", at = @At("RETURN"))
    private void afterKey(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValue() || mcaccess$previousText == null) return;
        EditBox box = (EditBox) (Object) this;
        if (key == GLFW.GLFW_KEY_HOME || key == GLFW.GLFW_KEY_END) readLine(box, "");
        else narrateChange(box, key);
        mcaccess$previousText = null;
    }

    @Inject(method = "charTyped", at = @At("HEAD"))
    private void beforeChar(char character, int modifiers, CallbackInfoReturnable<Boolean> ci) {
        capture((EditBox) (Object) this);
    }

    @Inject(method = "charTyped", at = @At("RETURN"))
    private void afterChar(char character, int modifiers, CallbackInfoReturnable<Boolean> ci) {
        if (ci.getReturnValue() && mcaccess$previousText != null) narrateChange((EditBox) (Object) this, 0);
        mcaccess$previousText = null;
    }

    @Unique
    private void capture(EditBox box) {
        mcaccess$previousText = null;
        if (!box.isFocused() || !LegacyAccessibility.enabled(NarrationFeature.SCREEN)) return;
        mcaccess$previousText = box.getValue();
        mcaccess$previousCursor = box.getCursorPosition();
    }

    @Unique
    private void narrateChange(EditBox box, int key) {
        LegacyTextNarration.changed(mcaccess$previousText, mcaccess$previousCursor, box.getValue(), box.getCursorPosition(), key);
    }

    @Unique
    private static void readLine(EditBox box, String prefix) {
        LegacyTextNarration.readLine(prefix, box.getValue(), box.getCursorPosition(), 1, false);
    }
}
