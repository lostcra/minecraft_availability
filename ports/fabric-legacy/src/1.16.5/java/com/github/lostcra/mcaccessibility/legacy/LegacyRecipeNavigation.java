package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.legacy.mixin.RecipeAccess;
import com.github.lostcra.mcaccessibility.navigation.SlotNavigation;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import org.lwjgl.glfw.GLFW;

public final class LegacyRecipeNavigation {
    private static WeakReference<Screen> active = new WeakReference<>(null);
    private static AbstractWidget selected;
    private static boolean tabSection;
    private static final ResourceLocation TOGGLE_TEXTURE = new ResourceLocation("textures/gui/recipe_button.png");

    private LegacyRecipeNavigation() {
    }

    public static boolean enter(Screen screen) {
        return enter(screen, false);
    }

    public static boolean enter(Screen screen, boolean tabs) {
        if (!(screen instanceof RecipeUpdateListener) || !LegacySpeech.inventoryEnabled()) return false;
        RecipeBookComponent book = book(screen);
        if (!book.isVisible() && !toggle(screen)) return false;
        active = new WeakReference<>(screen);
        selected = null;
        tabSection = tabs;
        saySelection(book);
        return true;
    }

    public static boolean key(Screen screen, int key) {
        if (screen == null || active.get() != screen || !LegacySpeech.inventoryEnabled()) return false;
        RecipeBookComponent book = book(screen);
        if (!book.isVisible()) return false;
        RecipeAccess.Page page = page(book);
        boolean variants = page.mcaccess$overlay().isVisible();
        List<AbstractWidget> buttons = controls(book, page);
        if (key == GLFW.GLFW_KEY_TAB || key == GLFW.GLFW_KEY_ESCAPE) {
            if (variants) closeVariants(book, page);
            else if (key == GLFW.GLFW_KEY_TAB && tabSection != Screen.hasShiftDown()) {
                tabSection = !tabSection;
                selected = null;
                saySelection(book);
            }
            else {
                if (!toggle(screen)) return false;
                active.clear();
                selected = null;
                LegacySpeech.speak(tr("returned_to_inventory"));
            }
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_LEFT: move(book, buttons, -1, 0); return true;
            case GLFW.GLFW_KEY_RIGHT: move(book, buttons, 1, 0); return true;
            case GLFW.GLFW_KEY_UP: move(book, buttons, 0, -1); return true;
            case GLFW.GLFW_KEY_DOWN: move(book, buttons, 0, 1); return true;
            case GLFW.GLFW_KEY_PAGE_UP:
            case GLFW.GLFW_KEY_PAGE_DOWN:
                if (!variants) {
                    if (click(book, key == GLFW.GLFW_KEY_PAGE_UP ? page.mcaccess$back() : page.mcaccess$forward(), 0)) {
                        selected = null;
                    }
                    saySelection(book);
                }
                return true;
            case GLFW.GLFW_KEY_R: saySelection(book); return true;
            case GLFW.GLFW_KEY_V:
                if (tabSection) return true;
                if (variants) closeVariants(book, page);
                else {
                    click(book, selection(buttons), 1);
                    if (page.mcaccess$overlay().isVisible()) selected = null;
                    saySelection(book);
                }
                return true;
            case GLFW.GLFW_KEY_ENTER:
            case GLFW.GLFW_KEY_SPACE:
                click(book, selection(buttons), 0);
                if (tabSection) saySelection(book);
                return true;
            default: return false;
        }
    }

    public static void draw(Screen screen, PoseStack pose) {
        if (active.get() != screen || !LegacySpeech.inventoryEnabled() || !book(screen).isVisible()) return;
        RecipeBookComponent recipeBook = book(screen);
        AbstractWidget widget = selection(controls(recipeBook, page(recipeBook)));
        if (widget == null) return;
        int x = widget.x - 1;
        int y = widget.y - 1;
        int right = widget.x + widget.getWidth();
        int bottom = widget.y + widget.getHeight();
        GuiComponent.fill(pose, x, y, right, y + 1, -1);
        GuiComponent.fill(pose, x, bottom, right + 1, bottom + 1, -1);
        GuiComponent.fill(pose, x, y, x + 1, bottom, -1);
        GuiComponent.fill(pose, right, y, right + 1, bottom, -1);
    }

    private static void move(RecipeBookComponent book, List<AbstractWidget> buttons, int x, int y) {
        AbstractWidget current = selection(buttons);
        if (current != null) {
            AbstractWidget next = SlotNavigation.findNeighbor(buttons, current, x, y, false, button -> button.x, button -> button.y);
            if (next != null) selected = next;
        }
        saySelection(book);
    }

    private static AbstractWidget selection(List<AbstractWidget> buttons) {
        if (!buttons.contains(selected)) selected = buttons.isEmpty() ? null : buttons.get(0);
        return selected;
    }

    private static void saySelection(RecipeBookComponent book) {
        RecipeAccess.Page page = page(book);
        List<AbstractWidget> buttons = controls(book, page);
        AbstractWidget widget = selection(buttons);
        if (widget == null) {
            LegacySpeech.speak(tr("empty_page"));
        } else if (widget instanceof RecipeBookTabButton) {
            String category = ((RecipeBookTabButton) widget).getCategory().name().toLowerCase(java.util.Locale.ROOT);
            LegacySpeech.speak(I18n.get("mcaccessibility.forge.inventory.section.tabs") + ". "
                    + I18n.get("mcaccessibility.forge.inventory.recipe_category." + category.substring(category.lastIndexOf('_') + 1)));
        } else if (widget instanceof RecipeButton) {
            RecipeButton button = (RecipeButton) widget;
            Recipe<?> recipe = button.getRecipe();
            LegacySpeech.speak(tr("page_status", page.mcaccess$currentPage() + 1, page.mcaccess$totalPages())
                    + ". " + describeRecipe(recipe, button.getCollection().isCraftable(recipe)));
        } else {
            RecipeAccess.Variant variant = (RecipeAccess.Variant) widget;
            LegacySpeech.speak(tr("variant_item", buttons.indexOf(widget) + 1, buttons.size())
                    + ". " + describeRecipe(variant.mcaccess$recipe(), variant.mcaccess$craftable()));
        }
    }

    private static String describeRecipe(Recipe<?> recipe, boolean craftable) {
        ItemStack output = recipe.getResultItem();
        String description = output.getHoverName().getString() + ". " + output.getCount()
                + ". " + tr(craftable ? "craftable" : "not_craftable");
        if (!AccessibilityConfig.get().isDetailedTooltips()) return description;
        List<String> ingredients = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] alternatives = ingredient.getItems();
            if (alternatives.length > 0) ingredients.add(alternatives[0].getHoverName().getString());
        }
        return ingredients.isEmpty() ? description : description + ". " + tr("ingredients") + " " + String.join(", ", ingredients);
    }

    private static void closeVariants(RecipeBookComponent book, RecipeAccess.Page page) {
        page.mcaccess$overlay().setVisible(false);
        selected = null;
        saySelection(book);
    }

    private static boolean click(RecipeBookComponent book, AbstractWidget button, int mouseButton) {
        return button != null && button.visible && book.mouseClicked(button.x + 2, button.y + 2, mouseButton);
    }

    private static List<AbstractWidget> buttons(RecipeAccess.Page page) {
        OverlayRecipeComponent overlay = page.mcaccess$overlay();
        List<? extends AbstractWidget> source = overlay.isVisible()
                ? ((RecipeAccess.Overlay) overlay).mcaccess$variants() : page.mcaccess$buttons();
        List<AbstractWidget> visible = new ArrayList<>();
        for (AbstractWidget button : source) {
            if (button.visible && button.active
                    && (!(button instanceof RecipeButton) || ((RecipeButton) button).getCollection() != null)) {
                visible.add(button);
            }
        }
        return visible;
    }

    private static List<AbstractWidget> controls(RecipeBookComponent book, RecipeAccess.Page page) {
        if (!tabSection || page.mcaccess$overlay().isVisible()) return buttons(page);
        List<AbstractWidget> visible = new ArrayList<>();
        for (RecipeBookTabButton tab : ((RecipeAccess.Book) book).mcaccess$tabs()) {
            if (tab.visible && tab.active) visible.add(tab);
        }
        return visible;
    }

    private static boolean toggle(Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof ImageButton && TOGGLE_TEXTURE.equals(((RecipeAccess.Toggle) child).mcaccess$texture())) {
                ImageButton toggle = (ImageButton) child;
                if (!toggle.active) return false;
                toggle.onPress();
                return true;
            }
        }
        return false;
    }

    private static RecipeBookComponent book(Screen screen) {
        return ((RecipeUpdateListener) screen).getRecipeBookComponent();
    }

    private static RecipeAccess.Page page(RecipeBookComponent book) {
        return (RecipeAccess.Page) ((RecipeAccess.Book) book).mcaccess$page();
    }

    private static String tr(String key, Object... args) {
        return I18n.get("mcaccessibility.recipe_book." + key, args);
    }
}
