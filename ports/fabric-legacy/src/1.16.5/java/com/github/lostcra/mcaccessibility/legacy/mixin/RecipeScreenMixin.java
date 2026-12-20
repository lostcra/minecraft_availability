package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.legacy.LegacyRecipeNavigation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({CraftingScreen.class, InventoryScreen.class, AbstractFurnaceScreen.class})
abstract class RecipeScreenMixin {
    @Inject(method = "render", at = @At("RETURN"))
    private void drawRecipeSelection(PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        LegacyRecipeNavigation.draw((Screen) (Object) this, pose);
    }
}
