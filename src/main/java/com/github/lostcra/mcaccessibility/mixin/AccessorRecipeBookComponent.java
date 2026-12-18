package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(RecipeBookComponent.class)
public interface AccessorRecipeBookComponent {
    @Accessor("tabButtons")
    List<RecipeBookTabButton> mcaccess$getTabButtons();

    @Accessor("selectedTab")
    RecipeBookTabButton mcaccess$getSelectedTab();

    @Accessor("filterButton")
    CycleButton<Boolean> mcaccess$getFilterButton();

    @Accessor("searchBox")
    EditBox mcaccess$getSearchBox();

    @Accessor("recipeBookPage")
    RecipeBookPage mcaccess$getRecipeBookPage();

    @Accessor("minecraft")
    Minecraft mcaccess$getMinecraft();

    @Invoker("getXOrigin")
    int mcaccess$getXOrigin();

    @Invoker("getYOrigin")
    int mcaccess$getYOrigin();

    @Invoker("isFiltering")
    boolean mcaccess$isFiltering();

    @Invoker("getRecipeFilterName")
    Component mcaccess$getRecipeFilterName();

    @Invoker("tryPlaceRecipe")
    boolean mcaccess$tryPlaceRecipe(RecipeCollection collection, RecipeDisplayId recipeId, boolean quickCraft);

    @Invoker("onTabButtonPress")
    void mcaccess$onTabButtonPress(Button button);

    @Invoker("toggleFiltering")
    void mcaccess$toggleFiltering();
}
