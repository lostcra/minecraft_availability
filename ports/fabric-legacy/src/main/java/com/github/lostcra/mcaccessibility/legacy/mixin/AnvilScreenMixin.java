package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilScreen.class)
abstract class AnvilScreenMixin {
    @Inject(method = "subInit", at = @At("RETURN"))
    private void startOnSlots(CallbackInfo ci) {
        if (LegacySpeech.inventoryEnabled()) {
            AnvilScreen screen = (AnvilScreen) (Object) this;
            EditBox name = ((AnvilNameAccessor) screen).mcaccess$getName();
            name.setCanLoseFocus(true);
            name.setFocus(false);
            screen.setFocused(null);
        }
    }

    @Redirect(method = "slotChanged", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AnvilScreen;setFocused(Lnet/minecraft/client/gui/components/events/GuiEventListener;)V"))
    private void keepFocus(AnvilScreen screen, GuiEventListener target) {
        if (!LegacySpeech.inventoryEnabled()) screen.setFocused(target);
    }
}
