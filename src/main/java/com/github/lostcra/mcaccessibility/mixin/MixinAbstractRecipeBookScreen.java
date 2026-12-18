package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.navigation.RecipeBookNavigator;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractRecipeBookScreen.class)
public class MixinAbstractRecipeBookScreen {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onRecipeBookScreenKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled() || !config.isKeyboardInventoryNav()) {
            return;
        }
        AbstractRecipeBookScreen<?> screen = (AbstractRecipeBookScreen<?>) (Object) this;
        if (RecipeBookNavigator.isActive() && RecipeBookNavigator.handleKeyPressed(screen, event)) {
            cir.setReturnValue(true);
        }
    }
}
