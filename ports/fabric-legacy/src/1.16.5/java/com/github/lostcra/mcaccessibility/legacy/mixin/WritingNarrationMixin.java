package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import com.github.lostcra.mcaccessibility.legacy.LegacyTextNarration;
import java.util.function.Supplier;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public interface WritingNarrationMixin {
    @Mixin(TextFieldHelper.class)
    abstract class Editing {
        @Shadow @Final private Supplier<String> getMessageFn;
        @Shadow public abstract int getCursorPos();
        @Unique private String mcaccess$previous;
        @Unique private int mcaccess$cursor;

        @Inject(method = "keyPressed", at = @At("HEAD"))
        private void captureKey(int key, CallbackInfoReturnable<Boolean> ci) { capture(); }

        @Inject(method = "charTyped", at = @At("HEAD"))
        private void captureCharacter(char character, CallbackInfoReturnable<Boolean> ci) { capture(); }

        @Inject(method = "keyPressed", at = @At("RETURN"))
        private void readKey(int key, CallbackInfoReturnable<Boolean> ci) { changed(ci.getReturnValue() ? key : 0); }

        @Inject(method = "charTyped", at = @At("RETURN"))
        private void readCharacter(char character, CallbackInfoReturnable<Boolean> ci) { changed(0); }

        @Unique
        private void capture() {
            mcaccess$previous = LegacyAccessibility.enabled(NarrationFeature.SCREEN) ? getMessageFn.get() : null;
            mcaccess$cursor = getCursorPos();
        }

        @Unique
        private void changed(int key) {
            if (mcaccess$previous != null) {
                LegacyTextNarration.changed(mcaccess$previous, mcaccess$cursor, getMessageFn.get(), getCursorPos(), key);
                mcaccess$previous = null;
            }
        }
    }

    @Mixin(SignEditScreen.class)
    abstract class Sign {
        @Shadow private int line;
        @Shadow private TextFieldHelper signField;
        @Shadow @Final private String[] messages;

        @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
        private void readSign(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> ci) {
            if (key == GLFW.GLFW_KEY_R && (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT)) == GLFW.GLFW_MOD_CONTROL
                    && LegacyAccessibility.enabled(NarrationFeature.SCREEN)) {
                speakLine();
                ci.setReturnValue(true);
            }
        }

        @Inject(method = "keyPressed", at = @At("RETURN"))
        private void readNewLine(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> ci) {
            if ((key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_ENTER)
                    && LegacyAccessibility.enabled(NarrationFeature.SCREEN)) speakLine();
        }

        @Unique
        private void speakLine() {
            LegacyTextNarration.readLine("", messages[line], signField.getCursorPos(), line + 1, true);
        }
    }

    @Mixin(BookEditScreen.class)
    abstract class Book {
        @Shadow private boolean isSigning;
        @Shadow private String title;
        @Shadow @Final private TextFieldHelper pageEdit;
        @Shadow @Final private TextFieldHelper titleEdit;
        @Shadow private String getCurrentPageText() { throw new AssertionError(); }

        @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
        private void readBook(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> ci) {
            if (key != GLFW.GLFW_KEY_R || (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT)) != GLFW.GLFW_MOD_CONTROL
                    || !LegacyAccessibility.enabled(NarrationFeature.SCREEN)) return;
            String text = isSigning ? title : getCurrentPageText();
            int cursor = Math.min(text.length(), (isSigning ? titleEdit : pageEdit).getCursorPos());
            int start = text.lastIndexOf('\n', cursor - 1) + 1;
            int end = text.indexOf('\n', cursor);
            int line = 1;
            for (int i = 0; i < start; i++) if (text.charAt(i) == '\n') line++;
            LegacyTextNarration.readLine("", text.substring(start, end < 0 ? text.length() : end), cursor - start, line, false);
            ci.setReturnValue(true);
        }
    }
}
