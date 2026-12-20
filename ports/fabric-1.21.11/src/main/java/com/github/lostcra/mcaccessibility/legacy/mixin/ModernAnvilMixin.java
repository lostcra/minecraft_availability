package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.compat.CompatSpeech;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilScreen.class)
abstract class ModernAnvilMixin {
    @Inject(method = "setInitialFocus()V", at = @At("HEAD"), cancellable = true)
    private void startOnSlots(CallbackInfo ci) {
        if (CompatSpeech.isEnabled()) {
            ((AnvilNameAccessor) this).mcaccess$getName().setCanLoseFocus(true);
            ci.cancel();
        }
    }

    @Redirect(method = "slotChanged", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AnvilScreen;setFocused(Lnet/minecraft/client/gui/components/events/GuiEventListener;)V"))
    private void keepFocus(AnvilScreen screen, GuiEventListener target) {
        if (!CompatSpeech.isEnabled()) screen.setFocused(target);
    }
}
