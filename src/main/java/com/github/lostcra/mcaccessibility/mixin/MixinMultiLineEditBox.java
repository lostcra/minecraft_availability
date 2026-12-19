package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.TextCursorNarration;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiLineEditBox.class)
public abstract class MixinMultiLineEditBox {
    @Shadow @Final private MultilineTextField textField;
    @Shadow public abstract String getValue();
    @Unique private final TextCursorNarration mcaccess$cursor = new TextCursorNarration();

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void beforeKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (TextCursorNarration.readShortcut(event)) {
            mcaccess$readLine();
            cir.setReturnValue(true);
        } else {
            mcaccess$cursor.capture(getValue(), textField.cursor());
        }
    }

    @Inject(method = "keyPressed", at = @At("RETURN"))
    private void afterKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) return;
        if (event.isUp() || event.isDown() || event.key() == InputConstants.KEY_HOME || event.key() == InputConstants.KEY_END) {
            mcaccess$readLine();
        } else {
            mcaccess$cursor.changed(getValue(), textField.cursor(), event);
        }
    }

    @Inject(method = "charTyped", at = @At("HEAD"))
    private void beforeChar(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
        mcaccess$cursor.capture(getValue(), textField.cursor());
    }

    @Inject(method = "charTyped", at = @At("RETURN"))
    private void afterChar(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) mcaccess$cursor.changed(getValue(), textField.cursor(), null);
    }

    @Inject(method = "onClick", at = @At("RETURN"))
    private void onClick(MouseButtonEvent event, boolean doubleClick, CallbackInfo ci) {
        mcaccess$readLine();
    }

    @Unique
    private void mcaccess$readLine() {
        if (!TextCursorNarration.enabled()) return;
        int line = textField.getLineAtCursor();
        var view = (AccessorMultilineStringView) (Object) textField.getLineView(line);
        String value = getValue();
        int start = view.mcaccess$getStart();
        int end = view.mcaccess$getEnd();
        int cursor = Math.clamp(textField.cursor(), start, end);
        TextCursorNarration.readLine(line, value.substring(start, end), value.codePointCount(start, cursor));
    }
}
