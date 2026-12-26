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
import mezz.jei.api.gui.IRecipeLayoutDrawable;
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
import mezz.jei.gui.recipes.RecipeLayoutWithButtons;
import mezz.jei.gui.recipes.RecipeTransferButtonController;
import mezz.jei.common.gui.JeiTooltip;
import mezz.jei.gui.overlay.bookmarks.BookmarkOverlay;
import mezz.jei.gui.overlay.elements.IElement;
import mezz.jei.gui.recipes.RecipesGui;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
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
        Navigation navigation = new Navigation(api, false);
        InventoryExtensions.register(navigation);
        InventoryExtensions.register(new Navigation(api, true));
        ClientTickEvents.END_CLIENT_TICK.register(client -> navigation.update(client.gui.screen()));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof RecipesGui recipe) {
                ScreenKeyboardEvents.allowKeyPress(screen).register((current, event) -> !navigation.recipeKey(recipe, event));
            }
        });
    }

    private static final class Navigation implements InventoryExtensions.Section {
        private static final Field CONTENTS = JeiFields.field(IngredientListOverlay.class, "contents");
        private static final Field BOOKMARK_GRID = JeiFields.field(BookmarkOverlay.class, "contents");
        private static final Field RECIPE_BUTTONS = JeiFields.field(RecipeGuiLayouts.class, "recipeLayoutsWithButtons");
        private static final Field TRANSFER = JeiFields.field(RecipeLayoutWithButtons.class, "transferButton");
        private static final Field LOGIC = JeiFields.field(RecipesGui.class, "logic");
        private static final int COLUMNS = 9;
        private static final int PAGE_SIZE = COLUMNS * 4;
        private final AccessibilityApi api;
        private final boolean bookmarks;
        private Screen inventory;
        private int selectedItem;
        private int catalogIndex;
        private Screen lastScreen;
        private List<IRecipeLayoutDrawable<?>> lastLayouts = List.of();
        private int selectedRecipe;
        private int selectedIngredient = -1;
        private String lastRecipePage;

        private Navigation(AccessibilityApi api, boolean bookmarks) {
            this.api = api;
            this.bookmarks = bookmarks;
        }

        @Override public String id() { return bookmarks ? "mcaccessibility_jei_bookmarks" : "mcaccessibility_jei"; }
        @Override public String title() { return tr(bookmarks ? "bookmarks" : "items"); }

        @Override public boolean available(AbstractContainerScreen<?> screen) { return runtime != null && (!bookmarks || bookmarkOverlay() != null); }
        @Override public boolean capturesKeyboard(AbstractContainerScreen<?> screen) {
            return runtime != null && runtime.getGuiRuntime().getIngredientListOverlay().hasKeyboardFocus();
        }

        @Override public void enter(AbstractContainerScreen<?> screen) {
            if (inventory != screen) {
                selectedItem = 0;
                catalogIndex = 0;
            }
            inventory = screen;
            announceSelection(". " + tr("inventory_hint"));
        }

        private void announceSelection(String hint) {
            IngredientGridWithNavigation grid = grid();
            if (grid != null) speak(itemText(grid, true) + hint);
            else speak(catalogText(catalog(), true) + hint);
        }

        private void search(AbstractContainerScreen<?> screen) {
            var filter = runtime.getGuiRuntime().getIngredientFilter();
            Minecraft.getInstance().setScreenAndShow(new SearchScreen(screen, filter.getFilterText(), query -> {
                filter.setFilterText(query);
                selectedItem = catalogIndex = 0;
            }, () -> {
                if (available(screen)) announceSelection("");
            }));
            speak(tr("search_hint"));
        }

        @Override public boolean key(AbstractContainerScreen<?> screen, KeyEvent event) {
            IngredientGridWithNavigation grid = grid();
            if (capturesKeyboard(screen)) return false;
            int key = event.key();
            if (key == InputConstants.KEY_TAB || key == InputConstants.KEY_ESCAPE) return false;
            if (key == InputConstants.KEY_F && !event.hasAltDown()) {
                search(screen);
                return true;
            }
            if (grid == null) return catalogKey(event);
            List<IngredientListSlot> slots = slots(grid);
            IngredientListSlot current = selected(slots);
            if (key == InputConstants.KEY_PAGEUP || key == InputConstants.KEY_PAGEDOWN) {
                if (key == InputConstants.KEY_PAGEUP) grid.getPageDelegate().previousPage();
                else grid.getPageDelegate().nextPage();
                selectedItem = 0;
                speak(itemText(grid, true));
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
                speak(itemText(grid, false));
                return true;
            }
            if (current == null) return false;
            ITypedIngredient<?> ingredient = current.getOptionalElement().orElseThrow().getTypedIngredient();
            if (bookmarkKey(ingredient, event)) return true;
            RecipeIngredientRole role = role(event);
            if (role != null || event.isConfirmation() || key == InputConstants.KEY_SPACE) {
                if (!open(ingredient, role == null ? RecipeIngredientRole.OUTPUT : role)) speak(tr("no_recipes"));
                return true;
            }
            if (key == InputConstants.KEY_R) {
                speak(itemText(grid, false));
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
            List<?> items = catalog();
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
                speak(catalogText(items, Math.abs(step) == PAGE_SIZE));
                return true;
            }
            RecipeIngredientRole role = role(event);
            if (!items.isEmpty()) {
                Object item = items.get(catalogIndex);
                var ingredient = item instanceof IElement<?> element ? element.getTypedIngredient()
                        : runtime.getIngredientManager().createTypedIngredient(VanillaTypes.ITEM_STACK, (ItemStack) item, false).orElse(null);
                if (ingredient != null && bookmarkKey(ingredient, event)) return true;
                if (ingredient != null && (role != null || event.isConfirmation() || event.key() == InputConstants.KEY_SPACE)) {
                    if (!open(ingredient, role == null ? RecipeIngredientRole.OUTPUT : role)) speak(tr("no_recipes"));
                    return true;
                }
            }
            if (event.key() == InputConstants.KEY_R) {
                speak(catalogText(items, false));
                return true;
            }
            return false;
        }

        private List<?> catalog() {
            List<?> items = bookmarks ? bookmarkOverlay().getBookmarkList().getElements()
                    : runtime.getGuiRuntime().getIngredientFilter().getFilteredItemStacks();
            catalogIndex = Math.min(catalogIndex, Math.max(0, items.size() - 1));
            return items;
        }

        private String catalogText(List<?> items, boolean announcePage) {
            Object entry = items.isEmpty() ? null : items.get(catalogIndex);
            String item = entry instanceof IElement<?> element ? name(element.getTypedIngredient())
                    : entry instanceof ItemStack stack ? stack.getHoverName().getString() : empty();
            return announcePage ? tr(bookmarks ? "bookmark_page" : "page", catalogIndex / PAGE_SIZE + 1,
                    Math.max(1, (items.size() + PAGE_SIZE - 1) / PAGE_SIZE)) + ". " + item : item;
        }

        private boolean bookmarkKey(ITypedIngredient<?> ingredient, KeyEvent event) {
            if (!runtime.getKeyMappings().getBookmark().isActiveAndMatches(InputConstants.getKey(event))) return false;
            var manager = runtime.getGuiRuntime().getBookmarkManager();
            boolean added = !manager.contains(ingredient);
            if (added ? manager.add(ingredient) : manager.remove(ingredient)) {
                speak(tr(added ? "bookmark_added" : "bookmark_removed", name(ingredient)));
            }
            return true;
        }

        private String empty() { return tr(bookmarks ? "bookmarks_empty" : "empty"); }

        @Override public void draw(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
            IngredientGridWithNavigation grid = grid();
            if (grid == null) return;
            IngredientListSlot slot = selected(slots(grid));
            if (slot != null) {
                ImmutableRect2i box = slot.getArea();
                graphics.outline(box.x() - 1, box.y() - 1, box.width() + 2, box.height() + 2, 0xFFFFEF80);
            }
        }

        private String itemText(IngredientGridWithNavigation grid, boolean announcePage) {
            IngredientListSlot slot = selected(slots(grid));
            String item = slot == null ? empty() : name(slot.getOptionalElement().orElseThrow().getTypedIngredient());
            IPaged pages = grid.getPageDelegate();
            return announcePage ? tr(bookmarks ? "bookmark_page" : "page", pages.getPageNumber() + 1, Math.max(1, pages.getPageCount())) + ". " + item : item;
        }

        private IngredientListSlot selected(List<IngredientListSlot> slots) {
            if (slots.isEmpty()) return null;
            selectedItem = Math.min(selectedItem, slots.size() - 1);
            return slots.get(selectedItem);
        }

        private static List<IngredientListSlot> slots(IngredientGridWithNavigation grid) {
            return grid.getSlots().filter(slot -> slot.getOptionalElement().isPresent()).toList();
        }

        private static BookmarkOverlay bookmarkOverlay() {
            return runtime.getGuiRuntime().getBookmarkOverlay() instanceof BookmarkOverlay overlay ? overlay : null;
        }

        private IngredientGridWithNavigation grid() {
            if (bookmarks) {
                BookmarkOverlay overlay = bookmarkOverlay();
                return overlay != null && overlay.isListDisplayed() ? JeiFields.get(BOOKMARK_GRID, overlay) : null;
            }
            if (runtime == null || !runtime.getGuiRuntime().getIngredientListOverlay().isListDisplayed()) return null;
            Object contents = JeiFields.get(CONTENTS, runtime.getGuiRuntime().getIngredientListOverlay());
            return contents instanceof IngredientGridWithNavigation grid ? grid : null;
        }

        private boolean recipeKey(RecipesGui screen, KeyEvent event) {
            if (runtime == null || !api.isNarrationEnabled(NarrationFeature.SCREEN)) return false;
            IRecipeGuiLogic logic = JeiFields.get(LOGIC, screen);
            if (logic == null) return false;
            if (runtime.getGuiRuntime().getIngredientListOverlay().hasKeyboardFocus()) return false;
            switch (event.key()) {
                case InputConstants.KEY_PAGEUP, InputConstants.KEY_PAGEDOWN -> {
                    if (event.key() == InputConstants.KEY_PAGEUP) logic.previousPage(); else logic.nextPage();
                    readPage(screen, false);
                    return true;
                }
                case InputConstants.KEY_TAB -> {
                    if (event.hasShiftDown()) logic.previousRecipeCategory(); else logic.nextRecipeCategory();
                    readPage(screen, false);
                    return true;
                }
                case InputConstants.KEY_BACKSPACE -> { screen.back(); return true; }
                default -> {}
            }
            var recipes = screen.getVisibleRecipeLayouts();
            if (recipes.isEmpty()) return false;
            selectedRecipe = Math.min(selectedRecipe, recipes.size() - 1);
            int vertical = event.key() == InputConstants.KEY_UP ? -1 : event.key() == InputConstants.KEY_DOWN ? 1 : 0;
            IRecipeLayoutDrawable<?> layout = recipes.get(selectedRecipe);
            if (vertical != 0 && !event.hasShiftDown()) {
                selectedRecipe = Math.floorMod(selectedRecipe + vertical, recipes.size());
                selectedIngredient = -1;
                speak(recipe(recipes.get(selectedRecipe), selectedRecipe + 1));
                return true;
            }
            var slots = layout.getRecipeSlotsView().getSlotViews().stream()
                    .filter(slot -> !slot.getAllIngredientsList().isEmpty()).toList();
            boolean enter = event.isConfirmation() && event.key() != InputConstants.KEY_SPACE;
            if (event.key() == InputConstants.KEY_T || (enter && selectedIngredient == slots.size())) {
                var transfer = transfer(screen, layout);
                if (transfer != null && transfer.transferRecipe(false, false)) speak(tr("transferred"));
                else speak(transferLabel(transfer));
                return true;
            }
            int step = event.key() == InputConstants.KEY_LEFT ? -1 : event.key() == InputConstants.KEY_RIGHT ? 1 : vertical;
            boolean repeat = event.key() == InputConstants.KEY_HOME && selectedIngredient >= 0 && selectedIngredient <= slots.size();
            if (step != 0 || repeat) {
                int from = selectedIngredient >= 0 ? selectedIngredient : step > 0 ? -1 : 0;
                selectedIngredient = Math.floorMod(from + step, slots.size() + 1);
                if (selectedIngredient == slots.size()) speak(transferLabel(transfer(screen, layout)));
                else {
                    IRecipeSlotView slot = slots.get(selectedIngredient);
                    String text = slot.getDisplayedIngredient().or(() -> slot.getAllIngredientsList().stream().findFirst())
                            .map(JeiAccess::name).orElse(tr("empty"));
                    int variants = slot.getAllIngredientsList().size();
                    if (variants > 1) text += ". " + tr("variants", variants);
                    speak(tr(slot.getRole().name().toLowerCase(java.util.Locale.ROOT), tr("slot", selectedIngredient + 1, text)));
                }
                return true;
            }
            if (selectedIngredient >= 0 && selectedIngredient < slots.size()) {
                var slot = slots.get(selectedIngredient);
                var ingredient = slot.getDisplayedIngredient().or(() -> slot.getAllIngredientsList().stream().findFirst());
                RecipeIngredientRole role = role(event);
                if ((role != null || enter) && ingredient.isPresent()) {
                    if (!open(ingredient.get(), role == null ? RecipeIngredientRole.OUTPUT : role)) speak(tr("no_recipes"));
                    return true;
                }
            }
            if (event.key() == InputConstants.KEY_R) {
                if (selectedIngredient == slots.size()) speak(transferLabel(transfer(screen, layout)));
                else speakPage(screen, recipes, true);
                return true;
            }
            return false;
        }

        private static RecipeTransferButtonController transfer(RecipesGui screen, IRecipeLayoutDrawable<?> layout) {
            List<IRecipeLayoutWithButtons<?>> buttons = JeiFields.get(RECIPE_BUTTONS, screen.getRecipeLayouts());
            if (buttons == null) return null;
            for (IRecipeLayoutWithButtons<?> entry : buttons) {
                if (entry.getRecipeLayout() == layout) return JeiFields.get(TRANSFER, entry);
            }
            return null;
        }

        private static String transferLabel(RecipeTransferButtonController transfer) {
            if (transfer == null) return tr("transfer_unavailable");
            var error = transfer.updateRecipeTransferError();
            if (error == null || error.getType().allowsTransfer) return tr("transfer");
            JeiTooltip tooltip = new JeiTooltip();
            error.getTooltip(tooltip);
            var lines = tooltip.getLegacyComponents().stream().map(Component::getString).toList();
            return tr("transfer_unavailable") + (lines.isEmpty() ? "" : ". " + String.join(". ", lines));
        }

        private void update(Screen screen) {
            if (runtime == null || !api.isNarrationEnabled(NarrationFeature.SCREEN) || !(screen instanceof RecipesGui recipe)) {
                lastScreen = null;
                lastLayouts = List.of();
                return;
            }
            var recipes = recipe.getVisibleRecipeLayouts();
            String page = recipeHeading(recipe);
            if (lastScreen != screen || !lastLayouts.equals(recipes) || !page.equals(lastRecipePage)) {
                readPage(recipe, lastScreen != screen);
            }
        }

        private void readPage(RecipesGui screen, boolean opened) {
            var recipes = screen.getVisibleRecipeLayouts();
            lastRecipePage = recipeHeading(screen);
            lastScreen = screen;
            lastLayouts = List.copyOf(recipes);
            selectedRecipe = 0;
            selectedIngredient = -1;
            speakPage(screen, recipes, opened);
        }

        private static String recipeHeading(RecipesGui screen) {
            String category = screen.getSelectedRecipeCategory().map(value -> value.getTitle().getString()).orElse("");
            IRecipeGuiLogic logic = JeiFields.get(LOGIC, screen);
            if (logic != null && logic.isScrolling()) {
                // In scroll mode the last group may start partway through JEI's first page of rows.
                // Count jumps by the viewport height so the final partial group is announced.
                int height = Math.max(1, logic.getVisibleScrollAmount());
                int page = 1 + (int) Math.ceil(logic.getScrollOffsetY() / height);
                int total = 1 + Math.ceilDiv(logic.getHiddenScrollAmount(), height);
                return tr("recipes", category, Math.min(page, total) + "/" + total);
            }
            return tr("recipes", category, (screen.getPageIndex() + 1) + "/" + Math.max(1, screen.getPageCount()));
        }

        private void speakPage(RecipesGui screen, List<IRecipeLayoutDrawable<?>> recipes, boolean hint) {
            List<String> lines = new ArrayList<>();
            lines.add(recipeHeading(screen));
            screen.getSelectedRecipeCategory().ifPresent(category -> {
                var stations = runtime.getRecipeManager().createCraftingStationLookup(category.getRecipeType()).get()
                        .map(JeiAccess::name).distinct().toList();
                if (!stations.isEmpty()) lines.add(tr("catalyst", String.join(", ", stations)));
            });
            if (!recipes.isEmpty()) lines.add(recipe(recipes.getFirst(), 1));
            if (recipes.size() > 1) lines.add(tr("recipes_on_page", recipes.size()));
            if (hint) lines.add(tr("recipe_hint"));
            speak(String.join(". ", lines));
        }

        private static String recipe(IRecipeLayoutDrawable<?> recipe, int number) {
            List<String> lines = new ArrayList<>();
            lines.add(tr("recipe", number));
            for (RecipeIngredientRole role : RecipeIngredientRole.values()) {
                List<String> ingredients = new ArrayList<>();
                int index = 0;
                for (IRecipeSlotView slot : recipe.getRecipeSlotsView().getSlotViews(role)) {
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

    private static final class SearchScreen extends Screen {
        private final Screen parent;
        private final String query;
        private final java.util.function.Consumer<String> apply;
        private final Runnable read;
        private EditBox field;

        private SearchScreen(Screen parent, String query, java.util.function.Consumer<String> apply, Runnable read) {
            super(Component.translatable("mcaccessibility.jei.search"));
            this.parent = parent;
            this.query = query;
            this.apply = apply;
            this.read = read;
        }

        @Override protected void init() {
            String value = field == null ? query : field.getValue();
            int fieldWidth = Math.min(280, width - 16);
            field = addRenderableWidget(new EditBox(font, (width - fieldWidth) / 2, height / 2, fieldWidth, 20, title));
            field.setMaxLength(1024);
            field.setValue(value);
        }

        @Override protected void setInitialFocus() { setInitialFocus(field); }

        @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            super.extractRenderState(graphics, mouseX, mouseY, delta);
            graphics.centeredText(font, title, width / 2, height / 2 - 16, 0xFFFFFFFF);
        }

        @Override public boolean isPauseScreen() { return false; }

        @Override public boolean keyPressed(KeyEvent event) {
            if (event.isConfirmation() && event.key() != InputConstants.KEY_SPACE) {
                apply.accept(field.getValue());
                onClose();
                return true;
            }
            return super.keyPressed(event);
        }

        @Override public void onClose() {
            minecraft.setScreenAndShow(parent);
            read.run();
        }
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
        return Minecraft.getInstance().gui.screen() != before || before instanceof RecipesGui;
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
