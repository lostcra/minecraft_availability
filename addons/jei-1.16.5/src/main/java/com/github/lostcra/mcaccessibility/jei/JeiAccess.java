package com.github.lostcra.mcaccessibility.jei;

import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility;
import com.github.lostcra.mcaccessibility.forge.ForgeSpeech;
import com.mojang.blaze3d.matrix.MatrixStack;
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
import mezz.jei.bookmarks.BookmarkList;
import mezz.jei.gui.overlay.bookmarks.BookmarkOverlay;
import mezz.jei.gui.ingredients.IIngredientListElement;
import mezz.jei.gui.overlay.IngredientGrid;
import mezz.jei.gui.overlay.IngredientGridWithNavigation;
import mezz.jei.gui.overlay.IngredientListOverlay;
import mezz.jei.gui.recipes.IRecipeGuiLogic;
import mezz.jei.gui.recipes.RecipeLayout;
import mezz.jei.gui.recipes.RecipeTransferButton;
import mezz.jei.gui.recipes.RecipesGui;
import mezz.jei.input.IPaged;
import mezz.jei.render.IngredientListBatchRenderer;
import mezz.jei.render.IngredientListSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.text.TranslationTextComponent;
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
        private static final Field BOOKMARK_GRID = JeiFields.field(BookmarkOverlay.class, "contents");
        private static final Field BOOKMARK_LIST = JeiFields.field(BookmarkOverlay.class, "bookmarkList");
        private static final int CATALOG_PAGE_SIZE = 36;
        private static final Field GRID = JeiFields.field(IngredientGridWithNavigation.class, "ingredientGrid");
        private static final Field GRID_PAGES = JeiFields.field(IngredientGridWithNavigation.class, "pageDelegate");
        private static final Field SLOTS = JeiFields.field(IngredientGrid.class, "guiIngredientSlots");
        private static final Field LOGIC = JeiFields.field(RecipesGui.class, "logic");
        private static final Field LAYOUTS = JeiFields.field(RecipesGui.class, "recipeLayouts");
        private List<RecipeLayout<?>> lastLayouts = Collections.emptyList();
        private Screen lastScreen;
        private int selectedRecipe;
        private int selectedIngredient = -1;
        private Object spokenIngredient;
        private String lastRecipePage;
        private int catalogPage;
        private int bookmarkPage;
        private Screen lastInventory;

        @Override public boolean handles(Screen screen) { return screen instanceof RecipesGui; }

        @Override public List<ForgeAccessibility.Section> inventorySections(ContainerScreen<?> screen) {
            if (runtime == null || !(runtime.getIngredientListOverlay() instanceof IngredientListOverlay)) {
                return Collections.emptyList();
            }
            if (lastInventory != screen) {
                lastInventory = screen;
                catalogPage = bookmarkPage = 0;
            }
            IngredientListOverlay overlay = (IngredientListOverlay) runtime.getIngredientListOverlay();
            IngredientGridWithNavigation grid = overlay.isListDisplayed() ? JeiFields.get(CONTENTS, overlay) : null;
            List<ForgeAccessibility.Section> sections = new ArrayList<>();
            sections.add(section(screen, grid, false));
            if (runtime.getBookmarkOverlay() instanceof BookmarkOverlay && bookmarkList() != null) {
                BookmarkOverlay bookmarks = (BookmarkOverlay) runtime.getBookmarkOverlay();
                sections.add(section(screen, bookmarks.isListDisplayed() ? JeiFields.get(BOOKMARK_GRID, bookmarks) : null, true));
            }
            return sections;
        }

        private ForgeAccessibility.Section section(ContainerScreen<?> screen, IngredientGridWithNavigation contents, boolean bookmarks) {
            IngredientGrid grid = JeiFields.get(GRID, contents);
            IPaged pages = JeiFields.get(GRID_PAGES, contents);
            IngredientListBatchRenderer slots = JeiFields.get(SLOTS, grid);
            String id = bookmarks ? "jei.bookmarks" : "jei";
            List<ForgeAccessibility.Control> controls = new ArrayList<>();
            int page;
            int pageCount;
            if (slots != null && pages != null) {
                page = pages.getPageNumber();
                pageCount = Math.max(1, pages.getPageCount());
                int index = 0;
                for (IngredientListSlot slot : slots.getAllGuiIngredientSlots()) {
                    if (slot.getIngredientRenderer() == null) continue;
                    Rectangle2d bounds = slot.getArea();
                    controls.add(control(id + "." + index++,
                            new Rectangle(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight()),
                            slot.getIngredientRenderer().getElement().getIngredient()));
                }
            } else {
                List<?> entries = bookmarks ? bookmarkList().getIngredientList("") : runtime.getIngredientFilter().getFilteredIngredients();
                pageCount = Math.max(1, (entries.size() + CATALOG_PAGE_SIZE - 1) / CATALOG_PAGE_SIZE);
                page = Math.min(bookmarks ? bookmarkPage : catalogPage, pageCount - 1);
                int start = page * CATALOG_PAGE_SIZE;
                for (int i = start; i < Math.min(start + CATALOG_PAGE_SIZE, entries.size()); i++) {
                    int slot = i - start;
                    Object entry = entries.get(i);
                    Object ingredient = bookmarks ? ((IIngredientListElement<?>) entry).getIngredient() : entry;
                    controls.add(control(id + "." + slot, new Rectangle(slot % 9 * 16, slot / 9 * 16, 0, 0), ingredient));
                }
            }
            if (controls.isEmpty()) {
                String empty = tr(bookmarks ? "bookmarks_empty" : "empty");
                controls.add(new ForgeAccessibility.Control(id + ".empty", new Rectangle(),
                        () -> empty, () -> empty, () -> {}, () -> {}));
            }
            return new ForgeAccessibility.Section(id, tr(bookmarks ? "bookmark_page" : "page", page + 1, pageCount)
                    + ". " + tr("inventory_hint"),
                    bookmarks ? -1 : GLFW.GLFW_KEY_J, controls, key -> {
                if (key == GLFW.GLFW_KEY_F) {
                    search(screen);
                    return true;
                }
                int step = key == GLFW.GLFW_KEY_PAGE_UP ? -1 : key == GLFW.GLFW_KEY_PAGE_DOWN ? 1 : 0;
                if (step == 0) return false;
                if (slots != null && pages != null) {
                    if (step < 0) pages.previousPage(); else pages.nextPage();
                } else if (bookmarks) bookmarkPage = Math.floorMod(page + step, pageCount);
                else catalogPage = Math.floorMod(page + step, pageCount);
                return true;
            });
        }

        private void search(ContainerScreen<?> screen) {
            Minecraft.getInstance().setScreen(new SearchScreen(screen, () -> {
                catalogPage = 0;
            }));
            ForgeSpeech.speak(tr("search_hint"));
        }

        private static BookmarkList bookmarkList() {
            return JeiFields.get(BOOKMARK_LIST, runtime.getBookmarkOverlay());
        }

        private static ForgeAccessibility.Control control(String id, Rectangle bounds, Object ingredient) {
            return new ForgeAccessibility.Control(id, bounds, () -> name(ingredient, true), () -> name(ingredient, true),
                    () -> open(ingredient, IFocus.Mode.OUTPUT, true), () -> open(ingredient, IFocus.Mode.INPUT, true),
                    key -> {
                        if (KeyBindings.bookmark.isActiveAndMatches(InputMappings.Type.KEYSYM.getOrCreate(key))) {
                            BookmarkList list = bookmarkList();
                            if (list != null) {
                                boolean added = !list.remove(ingredient);
                                if (added) list.add(ingredient);
                                ForgeSpeech.speak(tr(added ? "bookmark_added" : "bookmark_removed", name(ingredient, false)));
                            }
                            return true;
                        }
                        return ingredientKey(ingredient, key, true);
                    });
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
            if (logic == null || runtime.getIngredientListOverlay().hasKeyboardFocus()) return false;
            boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
            switch (key) {
                case GLFW.GLFW_KEY_PAGE_UP:
                case GLFW.GLFW_KEY_PAGE_DOWN:
                    if (key == GLFW.GLFW_KEY_PAGE_UP) logic.previousPage(); else logic.nextPage();
                    readPage(screen, false);
                    return true;
                case GLFW.GLFW_KEY_TAB:
                    if (shift) logic.previousRecipeCategory(); else logic.nextRecipeCategory();
                    readPage(screen, false);
                    return true;
                case GLFW.GLFW_KEY_BACKSPACE: ((RecipesGui) screen).back(); return true;
                default: break;
            }
            List<RecipeLayout<?>> recipes = layouts(screen);
            if (recipes.isEmpty()) return false;
            selectedRecipe = Math.min(selectedRecipe, recipes.size() - 1);
            int vertical = key == GLFW.GLFW_KEY_UP ? -1 : key == GLFW.GLFW_KEY_DOWN ? 1 : 0;
            if (vertical != 0 && !shift) {
                selectedRecipe = Math.floorMod(selectedRecipe + vertical, recipes.size());
                selectedIngredient = -1;
                ForgeSpeech.speak(recipe(recipes.get(selectedRecipe), selectedRecipe + 1));
                return true;
            }
            RecipeLayout<?> layout = recipes.get(selectedRecipe);
            RecipeTransferButton transfer = layout.getRecipeTransferButton();
            List<RecipePart> parts = new ArrayList<>();
            for (IIngredientType<?> type : runtime.getIngredientManager().getRegisteredIngredientTypes()) {
                layout.getIngredientsGroup(type).getGuiIngredients().entrySet().stream()
                        .sorted(Map.Entry.comparingByKey()).forEach(entry -> {
                            IGuiIngredient<?> slot = entry.getValue();
                            if (slot.getDisplayedIngredient() != null) {
                                parts.add(new RecipePart(slot.getDisplayedIngredient(), entry.getKey() + 1, slot.isInput()));
                            }
                        });
            }
            boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
            // Keep the order consistent with the spoken recipe, even when JEI puts the output in slot zero.
            parts.sort(java.util.Comparator.comparing(part -> !part.input));
            boolean hasTransfer = transfer != null && transfer.visible && transfer.active;
            int choices = parts.size() + (hasTransfer ? 1 : 0);
            if (key == GLFW.GLFW_KEY_SPACE) {
                ForgeSpeech.speak(recipe(layout, selectedRecipe + 1));
                return true;
            }
            if (key == GLFW.GLFW_KEY_T || (enter && hasTransfer && selectedIngredient == parts.size())) {
                if (transfer == null || !transfer.visible || !transfer.active) ForgeSpeech.speak(tr("transfer_unavailable"));
                else {
                    transfer.onRelease(transfer.x + transfer.getWidth() / 2.0, transfer.y + transfer.getHeight() / 2.0);
                    ForgeSpeech.speak(Minecraft.getInstance().screen != screen ? tr("transferred") : tr("transfer_unavailable"));
                }
                return true;
            }
            int step = key == GLFW.GLFW_KEY_LEFT ? -1 : key == GLFW.GLFW_KEY_RIGHT ? 1 : vertical;
            boolean repeat = key == GLFW.GLFW_KEY_HOME;
            if (choices > 0 && (step != 0 || repeat || key == GLFW.GLFW_KEY_END)) {
                if (key == GLFW.GLFW_KEY_END) {
                    selectedIngredient = parts.size() - 1;
                    for (int i = 0; i < parts.size(); i++) {
                        if (!parts.get(i).input) {
                            selectedIngredient = i;
                            break;
                        }
                    }
                } else {
                    int from = selectedIngredient >= 0 ? selectedIngredient : step > 0 ? -1 : 0;
                    selectedIngredient = Math.floorMod(from + step, choices);
                }
                selectedIngredient = Math.max(0, selectedIngredient);
                RecipePart part = selectedIngredient < parts.size() ? parts.get(selectedIngredient) : null;
                spokenIngredient = part == null ? null : part.ingredient;
                ForgeSpeech.speak(tr("position", selectedIngredient + 1, choices) + ". "
                        + (part == null ? transferLabel(transfer) : part.label()));
                return true;
            }
            if (selectedIngredient >= 0 && selectedIngredient < parts.size()) {
                // JEI cycles equivalent ingredients while the player listens.
                Object ingredient = spokenIngredient != null ? spokenIngredient : parts.get(selectedIngredient).ingredient;
                if (enter) {
                    open(ingredient, IFocus.Mode.OUTPUT, true);
                    return true;
                }
                if (ingredientKey(ingredient, key, true)) return true;
            }
            if (key == GLFW.GLFW_KEY_R) {
                if (selectedIngredient == parts.size()) ForgeSpeech.speak(transferLabel(transfer));
                else ForgeSpeech.speak(recipe(recipes.get(selectedRecipe), selectedRecipe + 1));
                return true;
            }
            return false;
        }

        private static String transferLabel(RecipeTransferButton button) {
            return button != null && button.visible && button.active ? tr("transfer") : tr("transfer_unavailable");
        }

        private static final class RecipePart {
            private final Object ingredient;
            private final int slot;
            private final boolean input;

            private RecipePart(Object ingredient, int slot, boolean input) {
                this.ingredient = ingredient;
                this.slot = slot;
                this.input = input;
            }

            private String label() {
                return tr(input ? "input" : "output", tr("slot", slot, name(ingredient, false)));
            }
        }

        @Override public void update(Screen screen) {
            if (runtime == null || !ForgeSpeech.screenNarrationEnabled() || !(screen instanceof RecipesGui)) {
                lastScreen = null;
                lastLayouts = Collections.emptyList();
                return;
            }
            List<RecipeLayout<?>> recipes = layouts(screen);
            String page = recipeHeading(screen);
            if (lastScreen != screen || !lastLayouts.equals(recipes) || !page.equals(lastRecipePage)) {
                readPage(screen, lastScreen != screen);
            }
        }

        private void readPage(Screen screen, boolean opened) {
            List<RecipeLayout<?>> recipes = layouts(screen);
            lastRecipePage = recipeHeading(screen);
            lastScreen = screen;
            lastLayouts = new ArrayList<>(recipes);
            selectedRecipe = 0;
            selectedIngredient = -1;
            speakPage(screen, recipes, opened);
        }

        private static List<RecipeLayout<?>> layouts(Screen screen) {
            List<RecipeLayout<?>> recipes = JeiFields.get(LAYOUTS, screen);
            return recipes == null ? Collections.emptyList() : recipes;
        }

        private static String recipeHeading(Screen screen) {
            IRecipeGuiLogic logic = JeiFields.get(LOGIC, screen);
            if (logic == null || logic.getSelectedRecipeCategory() == null) return tr("no_recipes");
            return tr("recipes", logic.getSelectedRecipeCategory().getTitleAsTextComponent().getString(), logic.getPageString());
        }

        private static void speakPage(Screen screen, List<RecipeLayout<?>> recipes, boolean hint) {
            List<String> lines = new ArrayList<>();
            lines.add(recipeHeading(screen));
            IRecipeGuiLogic logic = JeiFields.get(LOGIC, screen);
            if (logic != null) {
                List<String> stations = new ArrayList<>();
                for (Object station : logic.getRecipeCatalysts()) stations.add(name(station, false));
                if (!stations.isEmpty()) lines.add(tr("catalyst", String.join(", ", stations)));
            }
            if (!recipes.isEmpty()) lines.add(recipe(recipes.get(0), 1));
            if (recipes.size() > 1) lines.add(tr("recipes_on_page", recipes.size()));
            if (hint) lines.add(tr("controls_legacy"));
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

    private static final class SearchScreen extends Screen {
        private final Screen parent;
        private final Runnable resetSelection;
        private TextFieldWidget field;
        private boolean opening = true;

        private SearchScreen(Screen parent, Runnable resetSelection) {
            super(new TranslationTextComponent("mcaccessibility.jei.search"));
            this.parent = parent;
            this.resetSelection = resetSelection;
        }

        @Override protected void init() {
            String value = field == null ? "" : field.getValue();
            int fieldWidth = Math.min(280, width - 16);
            field = new TextFieldWidget(font, (width - fieldWidth) / 2, height / 2, fieldWidth, 20, title);
            field.setMaxLength(1024);
            field.setValue(value);
            field.setResponder(text -> ForgeSpeech.speak(text.isEmpty() ? tr("search") : text));
            children.add(field);
            setFocused(field);
            field.setFocus(true);
        }

        @Override public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
            renderBackground(matrices);
            drawCenteredString(matrices, font, title, width / 2, height / 2 - 16, 0xFFFFFF);
            field.render(matrices, mouseX, mouseY, delta);
            super.render(matrices, mouseX, mouseY, delta);
        }

        @Override public boolean charTyped(char character, int modifiers) {
            // The key that opened this screen can still produce a character in the same event poll.
            boolean shortcut = opening && InputMappings.isKeyDown(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_F);
            opening = false;
            return shortcut || super.charTyped(character, modifiers);
        }

        @Override public void tick() {
            opening = false;
            field.tick();
        }

        @Override public boolean isPauseScreen() { return false; }

        @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                if (runtime != null) {
                    runtime.getIngredientFilter().setFilterText(field.getValue());
                    resetSelection.run();
                    ForgeSpeech.speak(tr("search_results", runtime.getIngredientFilter().getFilteredIngredients().size()));
                }
                onClose();
                return true;
            }
            return super.keyPressed(key, scanCode, modifiers);
        }

        @Override public void onClose() { minecraft.setScreen(parent); }
    }

    private static boolean open(Object ingredient, IFocus.Mode mode, boolean announceMissing) {
        if (runtime == null) return false;
        IFocus<Object> focus = runtime.getRecipeManager().createFocus(mode, ingredient);
        Screen before = Minecraft.getInstance().screen;
        runtime.getRecipesGui().show(focus);
        boolean opened = Minecraft.getInstance().screen != before || before instanceof RecipesGui;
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
