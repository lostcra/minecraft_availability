package com.github.lostcra.mcaccessibility.jei;

import com.github.lostcra.mcaccessibility.api.AccessibilityApi;
import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.navigation.InventoryExtensions;
import com.github.lostcra.mcaccessibility.navigation.SlotNavigation;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.common.util.ImmutableRect2i;
import mezz.jei.gui.input.IPaged;
import mezz.jei.gui.overlay.IngredientListOverlay;
import mezz.jei.gui.overlay.ingredients.IngredientGridWithNavigation;
import mezz.jei.gui.overlay.ingredients.IngredientListSlot;
import mezz.jei.gui.recipes.IRecipeGuiLogic;
import mezz.jei.gui.recipes.IRecipeLayoutWithButtons;
import mezz.jei.gui.recipes.RecipeGuiLayouts;
import mezz.jei.gui.recipes.RecipesGui;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class JeiAccess implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override public Identifier getPluginUid() { return Identifier.fromNamespaceAndPath("mcaccessibility_jei", "accessibility"); }
    @Override public void onRuntimeAvailable(IJeiRuntime next) { runtime = next; }
    @Override public void onRuntimeUnavailable() { runtime = null; }

    static void initialize(AccessibilityApi api) {
        Navigation navigation = new Navigation(api);
        InventoryExtensions.register(navigation);
        ClientTickEvents.END_CLIENT_TICK.register(client -> navigation.update(client.gui.screen()));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof RecipesGui recipe) {
                ScreenKeyboardEvents.allowKeyPress(screen).register((current, event) -> !navigation.recipeKey(recipe, event));
            }
        });
    }

    private static final class Navigation implements InventoryExtensions.Section {
        private static final Field CONTENTS = JeiFields.field(IngredientListOverlay.class, "contents");
        private static final Field LOGIC = JeiFields.field(RecipesGui.class, "logic");
        private static final Field LAYOUTS = JeiFields.field(RecipeGuiLayouts.class, "recipeLayoutsWithButtons");
        private static final int COLUMNS = 9;
        private static final int PAGE_SIZE = COLUMNS * 4;
        private final AccessibilityApi api;
        private Screen inventory;
        private int selectedItem;
        private int catalogIndex;
        private Screen lastScreen;
        private List<IRecipeLayoutWithButtons<?>> lastLayouts = List.of();
        private int selectedRecipe;

        private Navigation(AccessibilityApi api) { this.api = api; }

        @Override public String id() { return "mcaccessibility_jei"; }
        @Override public String title() { return tr("items"); }

        @Override public boolean available(AbstractContainerScreen<?> screen) { return runtime != null; }
        @Override public boolean capturesKeyboard(AbstractContainerScreen<?> screen) {
            return runtime != null && runtime.getGuiRuntime().getIngredientListOverlay().hasKeyboardFocus();
        }

        @Override public void enter(AbstractContainerScreen<?> screen) {
            if (inventory != screen) {
                selectedItem = 0;
                catalogIndex = 0;
            }
            inventory = screen;
            IngredientGridWithNavigation grid = grid();
            if (grid != null) readItem(grid, true);
            else readCatalog(catalog(), true);
        }

        @Override public boolean key(AbstractContainerScreen<?> screen, KeyEvent event) {
            IngredientGridWithNavigation grid = grid();
            if (capturesKeyboard(screen)) return false;
            int key = event.key();
            if (key == InputConstants.KEY_TAB || key == InputConstants.KEY_ESCAPE) return false;
            if (grid == null) return catalogKey(event);
            List<IngredientListSlot> slots = slots(grid);
            IngredientListSlot current = selected(slots);
            if (key == InputConstants.KEY_PAGEUP || key == InputConstants.KEY_PAGEDOWN) {
                if (key == InputConstants.KEY_PAGEUP) grid.getPageDelegate().previousPage();
                else grid.getPageDelegate().nextPage();
                readItem(grid, true);
                return true;
            }
            int dx = key == InputConstants.KEY_LEFT ? -1 : key == InputConstants.KEY_RIGHT ? 1 : 0;
            int dy = key == InputConstants.KEY_UP ? -1 : key == InputConstants.KEY_DOWN ? 1 : 0;
            if (dx != 0 || dy != 0) {
                if (current != null) {
                    IngredientListSlot next = SlotNavigation.findNeighbor(slots, current, dx, dy, true,
                            slot -> slot.getArea().x(), slot -> slot.getArea().y());
                    if (next != null) selectedItem = slots.indexOf(next);
                }
                readItem(grid, false);
                return true;
            }
            if (current == null) return false;
            ITypedIngredient<?> ingredient = current.getOptionalElement().orElseThrow().getTypedIngredient();
            RecipeIngredientRole role = role(event);
            if (role != null || event.isConfirmation() || key == InputConstants.KEY_SPACE) {
                if (!open(ingredient, role == null ? RecipeIngredientRole.OUTPUT : role)) speak(tr("no_recipes"));
                return true;
            }
            if (key == InputConstants.KEY_R) {
                readItem(grid, false);
                return true;
            }
            return false;
        }

        @Override public boolean keyOnItem(ItemStack stack, KeyEvent event) {
            RecipeIngredientRole role = role(event);
            if (role == null || runtime == null || runtime.getGuiRuntime().getIngredientListOverlay().hasKeyboardFocus()) return false;
            return open(stack, role);
        }

        private boolean catalogKey(KeyEvent event) {
            List<ItemStack> items = catalog();
            int step = switch (event.key()) {
                case InputConstants.KEY_LEFT -> -1;
                case InputConstants.KEY_RIGHT -> 1;
                case InputConstants.KEY_UP -> -COLUMNS;
                case InputConstants.KEY_DOWN -> COLUMNS;
                case InputConstants.KEY_PAGEUP -> -PAGE_SIZE;
                case InputConstants.KEY_PAGEDOWN -> PAGE_SIZE;
                default -> 0;
            };
            if (step != 0) {
                catalogIndex = Math.clamp(catalogIndex + step, 0, Math.max(0, items.size() - 1));
                readCatalog(items, Math.abs(step) == PAGE_SIZE);
                return true;
            }
            RecipeIngredientRole role = role(event);
            if (!items.isEmpty() && (role != null || event.isConfirmation() || event.key() == InputConstants.KEY_SPACE)) {
                if (!open(items.get(catalogIndex), role == null ? RecipeIngredientRole.OUTPUT : role)) speak(tr("no_recipes"));
                return true;
            }
            if (event.key() == InputConstants.KEY_R) {
                readCatalog(items, false);
                return true;
            }
            return false;
        }

        private List<ItemStack> catalog() {
            List<ItemStack> items = runtime.getGuiRuntime().getIngredientFilter().getFilteredItemStacks();
            catalogIndex = Math.min(catalogIndex, Math.max(0, items.size() - 1));
            return items;
        }

        private void readCatalog(List<ItemStack> items, boolean announcePage) {
            String item = items.isEmpty() ? tr("empty") : items.get(catalogIndex).getHoverName().getString();
            speak(announcePage ? tr("page", catalogIndex / PAGE_SIZE + 1,
                    Math.max(1, (items.size() + PAGE_SIZE - 1) / PAGE_SIZE)) + ". " + item : item);
        }

        @Override public void draw(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
            IngredientGridWithNavigation grid = grid();
            if (grid == null) return;
            IngredientListSlot slot = selected(slots(grid));
            if (slot != null) {
                ImmutableRect2i box = slot.getArea();
                graphics.outline(box.x() - 1, box.y() - 1, box.width() + 2, box.height() + 2, 0xFFFFEF80);
            }
        }

        private void readItem(IngredientGridWithNavigation grid, boolean announcePage) {
            IngredientListSlot slot = selected(slots(grid));
            String item = slot == null ? tr("empty") : name(slot.getOptionalElement().orElseThrow().getTypedIngredient());
            IPaged pages = grid.getPageDelegate();
            speak(announcePage ? tr("page", pages.getPageNumber() + 1, Math.max(1, pages.getPageCount())) + ". " + item : item);
        }

        private IngredientListSlot selected(List<IngredientListSlot> slots) {
            if (slots.isEmpty()) return null;
            selectedItem = Math.min(selectedItem, slots.size() - 1);
            return slots.get(selectedItem);
        }

        private static List<IngredientListSlot> slots(IngredientGridWithNavigation grid) {
            return grid.getSlots().filter(slot -> slot.getOptionalElement().isPresent()).toList();
        }

        private static IngredientGridWithNavigation grid() {
            if (runtime == null || !runtime.getGuiRuntime().getIngredientListOverlay().isListDisplayed()) return null;
            Object contents = JeiFields.get(CONTENTS, runtime.getGuiRuntime().getIngredientListOverlay());
            return contents instanceof IngredientGridWithNavigation grid ? grid : null;
        }

        private boolean recipeKey(RecipesGui screen, KeyEvent event) {
            if (runtime == null || !api.isNarrationEnabled(NarrationFeature.SCREEN)) return false;
            IRecipeGuiLogic logic = JeiFields.get(LOGIC, screen);
            if (logic == null) return false;
            switch (event.key()) {
                case InputConstants.KEY_PAGEUP -> { logic.previousPage(); return true; }
                case InputConstants.KEY_PAGEDOWN -> { logic.nextPage(); return true; }
                case InputConstants.KEY_LEFT -> { logic.previousRecipeCategory(); return true; }
                case InputConstants.KEY_RIGHT -> { logic.nextRecipeCategory(); return true; }
                case InputConstants.KEY_UP, InputConstants.KEY_DOWN -> {
                    var recipes = layouts(screen);
                    if (!recipes.isEmpty()) {
                        selectedRecipe = Math.floorMod(selectedRecipe + (event.key() == InputConstants.KEY_UP ? -1 : 1), recipes.size());
                        speak(recipe(recipes.get(selectedRecipe), selectedRecipe + 1));
                    }
                    return true;
                }
                case InputConstants.KEY_R -> {
                    speakPage(screen, layouts(screen));
                    return true;
                }
                default -> { return false; }
            }
        }

        private void update(Screen screen) {
            if (runtime == null || !api.isNarrationEnabled(NarrationFeature.SCREEN) || !(screen instanceof RecipesGui recipe)) {
                lastScreen = null;
                lastLayouts = List.of();
                return;
            }
            var recipes = layouts(recipe);
            if (lastScreen != screen || !lastLayouts.equals(recipes)) {
                lastScreen = screen;
                lastLayouts = List.copyOf(recipes);
                selectedRecipe = 0;
                speakPage(recipe, recipes);
            }
        }

        private static List<IRecipeLayoutWithButtons<?>> layouts(RecipesGui screen) {
            List<IRecipeLayoutWithButtons<?>> recipes = JeiFields.get(LAYOUTS, screen.getRecipeLayouts());
            return recipes == null ? List.of() : recipes;
        }

        private void speakPage(RecipesGui screen, List<IRecipeLayoutWithButtons<?>> recipes) {
            IRecipeGuiLogic logic = JeiFields.get(LOGIC, screen);
            if (logic == null || logic.getSelectedRecipeCategory() == null) return;
            List<String> lines = new ArrayList<>();
            lines.add(tr("recipes", logic.getSelectedRecipeCategory().getTitle().getString(), logic.getPageString()));
            for (int i = 0; i < recipes.size(); i++) lines.add(recipe(recipes.get(i), i + 1));
            speak(String.join(". ", lines));
        }

        private static String recipe(IRecipeLayoutWithButtons<?> recipe, int number) {
            List<String> lines = new ArrayList<>();
            lines.add(tr("recipe", number));
            for (RecipeIngredientRole role : RecipeIngredientRole.values()) {
                List<String> ingredients = new ArrayList<>();
                int index = 0;
                for (IRecipeSlotView slot : recipe.getRecipeLayout().getRecipeSlotsView().getSlotViews(role)) {
                    index++;
                    var ingredient = slot.getDisplayedIngredient();
                    if (ingredient.isEmpty()) continue;
                    String text = tr("slot", index, name(ingredient.get()));
                    int variants = slot.getAllIngredientsList().size();
                    if (variants > 1) text += ". " + tr("variants", variants);
                    ingredients.add(text);
                }
                if (!ingredients.isEmpty()) lines.add(tr(role.name().toLowerCase(java.util.Locale.ROOT), String.join(". ", ingredients)));
            }
            return String.join(". ", lines);
        }

        private void speak(String text) { api.narrate(Component.literal(text), true); }
    }

    private static RecipeIngredientRole role(KeyEvent event) {
        if (runtime == null) return null;
        InputConstants.Key key = InputConstants.getKey(event);
        if (runtime.getKeyMappings().getShowRecipe().isActiveAndMatches(key)) return RecipeIngredientRole.OUTPUT;
        if (runtime.getKeyMappings().getShowUses().isActiveAndMatches(key)) return RecipeIngredientRole.INPUT;
        return null;
    }

    private static boolean open(ITypedIngredient<?> ingredient, RecipeIngredientRole role) {
        Screen before = Minecraft.getInstance().gui.screen();
        runtime.getGuiRuntime().getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory().createFocus(role, ingredient));
        return Minecraft.getInstance().gui.screen() != before;
    }

    private static boolean open(ItemStack stack, RecipeIngredientRole role) {
        Screen before = Minecraft.getInstance().gui.screen();
        runtime.getGuiRuntime().getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory().createFocus(role, VanillaTypes.ITEM_STACK, stack));
        return Minecraft.getInstance().gui.screen() != before;
    }

    private static <T> String name(ITypedIngredient<T> ingredient) {
        var helper = runtime.getIngredientManager().getIngredientHelper(ingredient.getType());
        String text = helper.getDisplayName(ingredient.getIngredient());
        long amount = helper.getAmount(ingredient.getIngredient());
        if (ingredient.getItemStack().isPresent()) return text + (amount > 1 ? " × " + amount : "");
        return amount > 1 ? text + ". " + tr("amount", amount) : text;
    }

    private static String tr(String key, Object... args) { return I18n.get("mcaccessibility.jei." + key, args); }
}
