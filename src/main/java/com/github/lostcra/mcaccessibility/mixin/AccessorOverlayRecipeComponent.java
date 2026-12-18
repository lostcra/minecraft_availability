package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(OverlayRecipeComponent.class)
public interface AccessorOverlayRecipeComponent {
    @Accessor("recipeButtons")
    List<AbstractWidget> mcaccess$getRecipeButtons();
}
