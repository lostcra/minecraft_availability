package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.TextCursorNarration;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BookEditScreen.class)
public class MixinBookEditScreen {
    @Shadow private MultiLineEditBox page;

    @Inject(method = "getNarrationMessage", at = @At("RETURN"), cancellable = true)
    private void narratePage(CallbackInfoReturnable<Component> cir) {
        if (page != null && TextCursorNarration.enabled()) {
            cir.setReturnValue(Component.empty().append(cir.getReturnValue())
                    .append(". ").append(TextCursorNarration.content(page.getValue())));
        }
    }
}
