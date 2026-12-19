package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.TextCursorNarration;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.JigsawBlockEditScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(JigsawBlockEditScreen.class)
public class MixinJigsawBlockEditor {
    @Shadow private EditBox nameEdit;
    @Shadow private EditBox targetEdit;
    @Shadow private EditBox poolEdit;
    @Shadow private Button doneButton;
    @Shadow private static boolean isValidIdentifier(String value) { throw new AssertionError(); }

    @Inject(method = "keyPressed", at = @At("RETURN"), cancellable = true)
    private void narrateInvalidFields(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || !event.isConfirmation() || doneButton.active || !TextCursorNarration.enabled()) return;
        List<Component> invalid = new ArrayList<>();
        for (EditBox field : List.of(nameEdit, targetEdit, poolEdit)) {
            if (!isValidIdentifier(field.getValue())) invalid.add(field.getMessage());
        }
        TextCursorNarration.speak(Component.translatable("mcaccessibility.block_editor.invalid_identifiers",
                CommonComponents.joinForNarration(invalid.toArray(Component[]::new))).getString());
        cir.setReturnValue(true);
    }
}
