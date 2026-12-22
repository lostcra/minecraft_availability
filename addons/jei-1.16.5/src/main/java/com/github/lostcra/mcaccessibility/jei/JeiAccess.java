package com.github.lostcra.mcaccessibility.jei;

import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility;
import com.github.lostcra.mcaccessibility.forge.ForgeSpeech;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.ingredient.IGuiIngredient;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.config.KeyBindings;
import mezz.jei.gui.overlay.IngredientGrid;
import mezz.jei.gui.overlay.IngredientGridWithNavigation;
import mezz.jei.gui.overlay.IngredientListOverlay;
import mezz.jei.gui.recipes.IRecipeGuiLogic;
import mezz.jei.gui.recipes.RecipeLayout;
import mezz.jei.gui.recipes.RecipesGui;
import mezz.jei.input.IPaged;
import mezz.jei.render.IngredientListBatchRenderer;
import mezz.jei.render.IngredientListSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.renderer.Rectangle2d;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.InputMappings;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.glfw.GLFW;

@JeiPlugin
public final class JeiAccess implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override public ResourceLocation getPluginUid() { return new ResourceLocation("mcaccessibility_jei", "accessibility"); }
    @Override public void onRuntimeAvailable(IJeiRuntime next) { runtime = next; }

    @Mod("mcaccessibility_jei")
    public static final class EntryPoint {
        public EntryPoint() {
            ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                    () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (remote, server) -> true));
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ForgeAccessibility.register(new Navigation()));
        }
    }

    private static final class Navigation implements ForgeAccessibility.Addon {
        private static final Field CONTENTS = JeiFields.field(IngredientListOverlay.class, "contents");
        private static final Field GRID = JeiFields.field(IngredientGridWithNavigation.class, "ingredientGrid");
        private static final Field GRID_PAGES = JeiFields.field(IngredientGridWithNavigation.class, "pageDelegate");
        private static final Field SLOTS = JeiFields.field(IngredientGrid.class, "guiIngredientSlots");
        private static final Field LOGIC = JeiFields.field(RecipesGui.class, "logic");
        private static final Field LAYOUTS = JeiFields.field(RecipesGui.class, "recipeLayouts");
        private List<RecipeLayout<?>> lastLayouts = Collections.emptyList();
        private Screen lastScreen;
        private int selectedRecipe;

        @Override public boolean handles(Screen screen) { return screen instanceof RecipesGui; }

        @Override public List<ForgeAccessibility.Section> inventorySections(ContainerScreen<?> screen) {
            if (runtime == null || !(runtime.getIngredientListOverlay() instanceof IngredientListOverlay)) return Collections.emptyList();
            IngredientListOverlay overlay = (IngredientListOverlay) runtime.getIngredientListOverlay();
            if (!overlay.isListDisplayed()) return Collections.emptyList();
            IngredientGridWithNavigation contents = JeiFields.get(CONTENTS, overlay);
            IngredientGrid grid = JeiFields.get(GRID, contents);
            IPaged pages = JeiFields.get(GRID_PAGES, contents);
            IngredientListBatchRenderer slots = JeiFields.get(SLOTS, grid);
            if (slots == null || pages == null) return Collections.emptyList();
            List<ForgeAccessibility.Control> controls = new ArrayList<>();
            int index = 0;
            for (IngredientListSlot slot : slots.getAllGuiIngredientSlots()) {
                if (slot.getIngredientRenderer() == null) continue;
                Object ingredient = slot.getIngredientRenderer().getElement().getIngredient();
                Rectangle2d bounds = slot.getArea();
                controls.add(new ForgeAccessibility.Control("jei." + index++,
                        new Rectangle(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight()),
                        () -> name(ingredient, true), () -> name(ingredient, true),
                        () -> open(ingredient, IFocus.Mode.OUTPUT, true), () -> open(ingredient, IFocus.Mode.INPUT, true),
                        key -> ingredientKey(ingredient, key, true)));
            }
            if (controls.isEmpty()) {
                Rectangle2d bounds = contents.getArea();
                controls.add(new ForgeAccessibility.Control("jei.empty", new Rectangle(bounds.getX(), bounds.getY(), 16, 16),
                        () -> tr("empty"), () -> tr("empty"), () -> {}, () -> {}));
            }
            return Collections.singletonList(new ForgeAccessibility.Section("jei", tr("page", pages.getPageNumber() + 1,
                    Math.max(1, pages.getPageCount())), GLFW.GLFW_KEY_J, controls, key -> {
                if (key == GLFW.GLFW_KEY_PAGE_UP) { pages.previousPage(); return true; }
                if (key == GLFW.GLFW_KEY_PAGE_DOWN) { pages.nextPage(); return true; }
                return false;
            }));
        }

        @Override public boolean inventoryItemKey(ItemStack stack, int key, int modifiers) {
            return ingredientKey(stack, key, false);
        }

        @Override public boolean inventoryInputCaptured(ContainerScreen<?> screen) {
            return runtime != null && runtime.getIngredientListOverlay().hasKeyboardFocus();
        }

        private static boolean ingredientKey(Object ingredient, int key, boolean announceMissing) {
            InputMappings.Input input = InputMappings.Type.KEYSYM.getOrCreate(key);
            if (KeyBindings.showRecipe.isActiveAndMatches(input)) return open(ingredient, IFocus.Mode.OUTPUT, announceMissing) || announceMissing;
            if (KeyBindings.showUses.isActiveAndMatches(input)) return open(ingredient, IFocus.Mode.INPUT, announceMissing) || announceMissing;
            return false;
        }

        @Override public boolean screenKey(Screen screen, int key, int modifiers) {
            if (!ForgeSpeech.screenNarrationEnabled() || runtime == null || !(screen instanceof RecipesGui)) return false;
            IRecipeGuiLogic logic = JeiFields.get(LOGIC, screen);
            if (logic == null) return false;
            switch (key) {
                case GLFW.GLFW_KEY_PAGE_UP: logic.previousPage(); return true;
                case GLFW.GLFW_KEY_PAGE_DOWN: logic.nextPage(); return true;
                case GLFW.GLFW_KEY_LEFT: logic.previousRecipeCategory(); return true;
                case GLFW.GLFW_KEY_RIGHT: logic.nextRecipeCategory(); return true;
                case GLFW.GLFW_KEY_UP:
                case GLFW.GLFW_KEY_DOWN:
                    List<RecipeLayout<?>> recipes = layouts(screen);
                    if (!recipes.isEmpty()) {
                        selectedRecipe = Math.floorMod(selectedRecipe + (key == GLFW.GLFW_KEY_UP ? -1 : 1), recipes.size());
                        ForgeSpeech.speak(recipe(recipes.get(selectedRecipe), selectedRecipe + 1));
                    }
                    return true;
                case GLFW.GLFW_KEY_R: speakPage(screen, layouts(screen)); return true;
                default: return false;
            }
        }

        @Override public void update(Screen screen) {
            if (runtime == null || !ForgeSpeech.screenNarrationEnabled() || !(screen instanceof RecipesGui)) {
                lastScreen = null;
                lastLayouts = Collections.emptyList();
                return;
            }
            List<RecipeLayout<?>> recipes = layouts(screen);
            if (lastScreen != screen || !lastLayouts.equals(recipes)) {
                lastScreen = screen;
                lastLayouts = new ArrayList<>(recipes);
                selectedRecipe = 0;
                speakPage(screen, recipes);
            }
        }

        private static List<RecipeLayout<?>> layouts(Screen screen) {
            List<RecipeLayout<?>> recipes = JeiFields.get(LAYOUTS, screen);
            return recipes == null ? Collections.emptyList() : recipes;
        }

        private static void speakPage(Screen screen, List<RecipeLayout<?>> recipes) {
            IRecipeGuiLogic logic = JeiFields.get(LOGIC, screen);
            if (logic == null || logic.getSelectedRecipeCategory() == null) return;
            List<String> lines = new ArrayList<>();
            lines.add(tr("recipes", logic.getSelectedRecipeCategory().getTitleAsTextComponent().getString(), logic.getPageString()));
            for (int i = 0; i < recipes.size(); i++) lines.add(recipe(recipes.get(i), i + 1));
            ForgeSpeech.speak(String.join(". ", lines));
        }

        private static String recipe(RecipeLayout<?> recipe, int number) {
            List<String> inputs = new ArrayList<>();
            List<String> outputs = new ArrayList<>();
            for (IIngredientType<?> type : runtime.getIngredientManager().getRegisteredIngredientTypes()) {
                recipe.getIngredientsGroup(type).getGuiIngredients().entrySet().stream()
                        .sorted(Map.Entry.comparingByKey()).forEach(entry -> {
                            IGuiIngredient<?> slot = entry.getValue();
                            Object displayed = slot.getDisplayedIngredient();
                            if (displayed == null) return;
                            String text = tr("slot", entry.getKey() + 1, name(displayed, false));
                            int variants = slot.getAllIngredients().size();
                            if (variants > 1) text += ". " + tr("variants", variants);
                            (slot.isInput() ? inputs : outputs).add(text);
                        });
            }
            List<String> lines = new ArrayList<>();
            lines.add(tr("recipe", number));
            if (!inputs.isEmpty()) lines.add(tr("input", String.join(". ", inputs)));
            if (!outputs.isEmpty()) lines.add(tr("output", String.join(". ", outputs)));
            return String.join(". ", lines);
        }
    }

    private static boolean open(Object ingredient, IFocus.Mode mode, boolean announceMissing) {
        if (runtime == null) return false;
        IFocus<Object> focus = runtime.getRecipeManager().createFocus(mode, ingredient);
        Screen before = Minecraft.getInstance().screen;
        runtime.getRecipesGui().show(focus);
        boolean opened = Minecraft.getInstance().screen != before;
        if (!opened && announceMissing) ForgeSpeech.speak(tr("no_recipes"));
        return opened;
    }

    private static String name(Object ingredient, boolean details) {
        if (ingredient instanceof ItemStack) {
            ItemStack stack = (ItemStack) ingredient;
            if (details) return ForgeSpeech.item(stack);
            return stack.getHoverName().getString() + (stack.getCount() > 1 ? " × " + stack.getCount() : "");
        }
        String text = runtime.getIngredientManager().getIngredientHelper(ingredient).getDisplayName(ingredient);
        if (ingredient instanceof net.minecraftforge.fluids.FluidStack) {
            return text + ". " + tr("fluid", ((net.minecraftforge.fluids.FluidStack) ingredient).getAmount());
        }
        return text;
    }

    private static String tr(String key, Object... args) { return I18n.get("mcaccessibility.jei." + key, args); }
}
