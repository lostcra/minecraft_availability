package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.TextCursorNarration;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSignEditScreen.class)
public class MixinSignEditScreen {
    @Shadow @Final private String[] messages;
    @Shadow @Final private TextFieldHelper signField;
    @Shadow private int line;
    @Unique private final TextCursorNarration mcaccess$cursor = new TextCursorNarration();
    @Unique private int mcaccess$lastLine;

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void beforeKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        var screen = (AbstractSignEditScreen) (Object) this;
        if (TextCursorNarration.readShortcut(event)) {
            TextCursorNarration.readSignLine(line, messages[line], signField.getCursorPos());
            cir.setReturnValue(true);
        } else if (TextCursorNarration.enabled() && event.isConfirmation() && screen.getFocused() instanceof Button done) {
            cir.setReturnValue(done.keyPressed(event));
        } else {
            mcaccess$lastLine = line;
            mcaccess$cursor.capture(messages[line], signField.getCursorPos());
        }
    }

    @Inject(method = "keyPressed", at = @At("RETURN"))
    private void afterKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) return;
        if (line != mcaccess$lastLine || event.isUp() || event.isDown()) {
            TextCursorNarration.readSignLine(line, messages[line], signField.getCursorPos());
        } else {
            mcaccess$cursor.changed(messages[line], signField.getCursorPos(), event);
        }
    }

    @Inject(method = "charTyped", at = @At("HEAD"))
    private void beforeChar(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
        mcaccess$cursor.capture(messages[line], signField.getCursorPos());
    }

    @Inject(method = "charTyped", at = @At("RETURN"))
    private void afterChar(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
        mcaccess$cursor.changed(messages[line], signField.getCursorPos(), null);
    }
}
