package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.navigation.InventoryNavigator;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnvilScreen.class)
public class MixinAnvilScreen {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!event.isCycleFocus() || !config.isMasterEnabled() || !config.isKeyboardInventoryNav()) return;
        AnvilScreen screen = (AnvilScreen) (Object) this;
        if (((AccessorAnvilScreen) screen).mcaccess$getNameBox().isFocused()) {
            InventoryNavigator.leaveAnvilName(screen, !event.hasShiftDown());
            cir.setReturnValue(true);
        }
    }
}
