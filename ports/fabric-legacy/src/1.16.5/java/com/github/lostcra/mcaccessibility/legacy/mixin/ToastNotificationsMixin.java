package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public interface ToastNotificationsMixin {
    @Mixin(AdvancementToast.class)
    abstract class Advancements {
        @Inject(method = "<init>", at = @At("RETURN"))
        private void announce(Advancement advancement, CallbackInfo ci) {
            DisplayInfo display = advancement.getDisplay();
            if (display != null && LegacyAccessibility.enabled(NarrationFeature.ADVANCEMENTS)) {
                LegacySpeech.speak(display.getTitle().getString() + ". " + display.getDescription().getString() + ". "
                        + I18n.get("mcaccessibility.advancements.completed"), false);
            }
        }
    }

    @Mixin(RecipeToast.class)
    abstract class Recipes {
        @Inject(method = {"<init>", "addItem"}, at = @At("RETURN"))
        private void announce(Recipe<?> recipe, CallbackInfo ci) {
            if (AccessibilityConfig.get().isHintNarrationEnabled()) {
                LegacySpeech.speak(I18n.get("recipe.toast.title") + ". "
                        + recipe.getResultItem().getHoverName().getString(), false);
            }
        }
    }

    @Mixin(TutorialToast.class)
    abstract class Tutorial {
        @Inject(method = "<init>", at = @At("RETURN"))
        private void announce(TutorialToast.Icons icon, Component title, Component description,
                              boolean progressBar, CallbackInfo ci) {
            if (AccessibilityConfig.get().isHintNarrationEnabled()) {
                LegacySpeech.speak(title.getString() + (description == null ? "" : ". " + description.getString()), false);
            }
        }
    }
}
