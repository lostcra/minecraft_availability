package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.TextCursorNarration;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(AbstractCommandBlockEditScreen.class)
public class MixinCommandBlockEditor {
    @Redirect(method = "init", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/components/CycleButton;booleanBuilder(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;Z)Lnet/minecraft/client/gui/components/CycleButton$Builder;"))
    private CycleButton.Builder<Boolean> narrateOutputToggle(Component yes, Component no, boolean value) {
        var builder = CycleButton.booleanBuilder(yes, no, value);
        if (TextCursorNarration.enabled()) {
            builder.withCustomNarration(button -> Component.translatable("mcaccessibility.block_editor.track_output",
                    Component.translatable(button.getValue() ? "options.on" : "options.off")));
        }
        return builder;
    }
}
