package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
abstract class ItemTooltipMixin {
    @Unique private String mcaccess$tooltip;
    @Unique private long mcaccess$tooltipSeen;

    @Inject(method = "getTooltipFromItem", at = @At("RETURN"))
    private void readTooltip(ItemStack stack, CallbackInfoReturnable<List<Component>> cir) {
        if (!((Object) this instanceof AbstractContainerScreen) || stack.isEmpty() || !LegacySpeech.isEnabled()
                || !AccessibilityConfig.get().isInventoryNarrationEnabled()) return;
        String text = stack.getHoverName().getString();
        if (stack.getCount() > 1) text += ". " + I18n.get("mcaccessibility.inventory.count", stack.getCount());
        text += LegacyAccessibility.itemDetails(stack, cir.getReturnValue());
        long now = System.nanoTime();
        if (!text.equals(mcaccess$tooltip) || now - mcaccess$tooltipSeen > 500_000_000L) LegacySpeech.speak(text);
        mcaccess$tooltip = text;
        mcaccess$tooltipSeen = now;
    }
}
