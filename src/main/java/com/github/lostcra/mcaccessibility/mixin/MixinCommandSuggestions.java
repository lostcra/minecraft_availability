package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.TextCursorNarration;
import net.minecraft.client.GameNarrator;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.CommandSuggestions$SuggestionsList")
public class MixinCommandSuggestions {
    @Shadow private int lastNarratedEntry;

    @Inject(method = "cycle", at = @At("HEAD"))
    private void repeatSuggestionOnNavigation(int step, CallbackInfo ci) {
        if (TextCursorNarration.enabled()) lastNarratedEntry = -1;
    }

    @Redirect(method = "select", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/GameNarrator;saySystemNow(Lnet/minecraft/network/chat/Component;)V"))
    private void narrateSuggestion(GameNarrator narrator, Component suggestion) {
        if (TextCursorNarration.enabled()) TextCursorNarration.speak(suggestion.getString());
        else narrator.saySystemNow(suggestion);
    }
}
