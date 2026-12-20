package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.navigation.InventoryNavigator;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnvilScreen.class)
public class MixinAnvilScreen {
    @Inject(method = "setInitialFocus", at = @At("HEAD"), cancellable = true)
    private void startOnAnvilSlots(CallbackInfo ci) {
        if (mcaccess$usesKeyboardNavigation()) {
            ((AccessorAnvilScreen) this).mcaccess$getNameBox().setCanLoseFocus(true);
            ci.cancel();
        }
    }

    @Redirect(method = "slotChanged", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AnvilScreen;setFocused(Lnet/minecraft/client/gui/components/events/GuiEventListener;)V"))
    private void keepFocusWhenInputChanges(AnvilScreen screen, GuiEventListener name) {
        if (!mcaccess$usesKeyboardNavigation()) {
            screen.setFocused(name);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!event.isCycleFocus() || !mcaccess$usesKeyboardNavigation()) return;
        AnvilScreen screen = (AnvilScreen) (Object) this;
        EditBox name = ((AccessorAnvilScreen) screen).mcaccess$getNameBox();
        if (name.isFocused()) {
            InventoryNavigator.leaveAnvilName(screen, !event.hasShiftDown());
        } else {
            InventoryNavigator.cycleBlock(screen, !event.hasShiftDown());
        }
        cir.setReturnValue(true);
    }

    @Unique
    private static boolean mcaccess$usesKeyboardNavigation() {
        AccessibilityConfig config = AccessibilityConfig.get();
        return config.isMasterEnabled() && config.isKeyboardInventoryNav();
    }
}
