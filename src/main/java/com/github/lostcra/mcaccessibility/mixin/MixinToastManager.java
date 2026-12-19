package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.navigation.AdvancementNavigator;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ToastManager.class)
public class MixinToastManager {
    @Inject(method = "addToast", at = @At("HEAD"))
    private void onAddToast(Toast toast, CallbackInfo ci) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled()) {
            return;
        }
        if (toast instanceof AdvancementToast advToast && config.isAdvancementNarrationEnabled()) {
            AdvancementHolder holder = ((AccessorAdvancementToast) advToast).mcaccess$getAdvancement();
            AdvancementNavigator.announceCompleted(holder);
        } else if (config.isHintNarrationEnabled() && toast instanceof RecipeToast) {
            String title = Component.translatable("recipe.toast.title").getString();
            String description = Component.translatable("recipe.toast.description").getString();
            SpeechEngine.getInstance().speak(title + " " + description, false);
        } else if (config.isHintNarrationEnabled() && toast instanceof TutorialToast tutorial) {
            StringBuilder text = new StringBuilder();
            for (FormattedCharSequence line : ((AccessorTutorialToast) tutorial).mcaccess$getLines()) {
                if (!text.isEmpty()) text.append(' ');
                line.accept((index, style, codePoint) -> {
                    text.appendCodePoint(codePoint);
                    return true;
                });
            }
            SpeechEngine.getInstance().speak(text.toString(), false);
        }
    }
}
