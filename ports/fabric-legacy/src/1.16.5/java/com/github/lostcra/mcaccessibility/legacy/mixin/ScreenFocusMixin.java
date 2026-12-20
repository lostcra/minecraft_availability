package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.AbstractContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerEventHandler.class)
abstract class ScreenFocusMixin {
    @Shadow public abstract GuiEventListener getFocused();

    @Inject(method = "setFocused", at = @At("HEAD"))
    private void narrateFocusedControl(GuiEventListener target, CallbackInfo ci) {
        if ((Object) this instanceof Screen && target != getFocused() && target instanceof AbstractWidget
                && !(target instanceof EditBox) && LegacyAccessibility.enabled(NarrationFeature.SCREEN)) {
            LegacySpeech.speak(((AbstractWidget) target).getMessage().getString());
        }
    }
}
