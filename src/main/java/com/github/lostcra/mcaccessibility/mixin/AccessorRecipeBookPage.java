package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(RecipeBookPage.class)
public interface AccessorRecipeBookPage {
    @Accessor("buttons")
    List<RecipeButton> mcaccess$getButtons();

    @Accessor("hoveredButton")
    RecipeButton mcaccess$getHoveredButton();

    @Accessor("overlay")
    OverlayRecipeComponent mcaccess$getOverlay();

    @Accessor("forwardButton")
    ImageButton mcaccess$getForwardButton();

    @Accessor("backButton")
    ImageButton mcaccess$getBackButton();

    @Accessor("totalPages")
    int mcaccess$getTotalPages();

    @Accessor("currentPage")
    int mcaccess$getCurrentPage();

    @Accessor("currentPage")
    void mcaccess$setCurrentPage(int page);

    @Accessor("recipeCollections")
    List<RecipeCollection> mcaccess$getRecipeCollections();

    @Invoker("updateButtonsForPage")
    void mcaccess$updateButtonsForPage();
}
