package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractRecipeBookScreen.class)
public interface AccessorAbstractRecipeBookScreen {
    @Accessor("recipeBookComponent")
    RecipeBookComponent<?> mcaccess$getRecipeBookComponent();

    @Invoker("onRecipeBookButtonClick")
    void mcaccess$onRecipeBookButtonClick();
}
