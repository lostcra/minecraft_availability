package com.github.lostcra.mcaccessibility.legacy.mixin;

import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StateSwitchingButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

public interface RecipeAccess {
    @Mixin(RecipeBookComponent.class)
    interface Book {
        @Accessor("recipeBookPage") RecipeBookPage mcaccess$page();
    }

    @Mixin(RecipeBookPage.class)
    interface Page {
        @Accessor("buttons") List<RecipeButton> mcaccess$buttons();
        @Accessor("forwardButton") StateSwitchingButton mcaccess$forward();
        @Accessor("backButton") StateSwitchingButton mcaccess$back();
        @Accessor("overlay") OverlayRecipeComponent mcaccess$overlay();
        @Accessor("currentPage") int mcaccess$currentPage();
        @Accessor("totalPages") int mcaccess$totalPages();
    }

    @Mixin(OverlayRecipeComponent.class)
    interface Overlay {
        @Accessor("recipeButtons") List<? extends AbstractWidget> mcaccess$variants();
    }

    @Mixin(AbstractContainerScreen.class)
    interface Container {
        @Accessor("imageWidth") int mcaccess$imageWidth();
        @Accessor("leftPos") void mcaccess$setLeft(int position);
    }
}
