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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import org.lwjgl.glfw.GLFW;

public final class LegacyRecipeNavigation {
    private static WeakReference<Screen> active = new WeakReference<>(null);
    private static AbstractWidget selected;

    private LegacyRecipeNavigation() {
    }

    public static boolean enter(Screen screen) {
        if (!(screen instanceof RecipeUpdateListener) || !(screen instanceof RecipeAccess.Container)
                || !LegacySpeech.inventoryEnabled()) return false;
        RecipeBookComponent book = book(screen);
        if (!book.isVisible()) toggle(screen, book);
        active = new WeakReference<>(screen);
        selected = null;
        saySelection(book);
        return true;
    }

    public static boolean key(Screen screen, int key) {
        if (screen == null || active.get() != screen || !LegacySpeech.inventoryEnabled()) return false;
        RecipeBookComponent book = book(screen);
        if (!book.isVisible()) return false;
        RecipeAccess.Page page = page(book);
        boolean variants = page.mcaccess$overlay().isVisible();
        List<AbstractWidget> buttons = buttons(page);
        if (key == GLFW.GLFW_KEY_TAB || key == GLFW.GLFW_KEY_ESCAPE) {
            if (variants) closeVariants(book, page);
            else {
                toggle(screen, book);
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
                return true;
            default: return false;
        }
    }

    public static void draw(Screen screen, PoseStack pose) {
        if (active.get() != screen || !LegacySpeech.inventoryEnabled() || !book(screen).isVisible()) return;
        AbstractWidget widget = selection(buttons(page(book(screen))));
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
        List<AbstractWidget> buttons = buttons(page);
        AbstractWidget widget = selection(buttons);
        if (widget == null) {
            LegacySpeech.speak(tr("empty_page"));
        } else if (widget instanceof RecipeButton) {
            RecipeButton button = (RecipeButton) widget;
            Recipe<?> recipe = button.getRecipe();
            ItemStack output = recipe.getResultItem();
            StringBuilder description = new StringBuilder(tr("page_status", page.mcaccess$currentPage() + 1, page.mcaccess$totalPages()))
                    .append(". ").append(output.getHoverName().getString()).append(". ").append(output.getCount())
                    .append(". ").append(tr(button.getCollection().isCraftable(recipe) ? "craftable" : "not_craftable"));
            if (AccessibilityConfig.get().isDetailedTooltips()) {
                List<String> ingredients = new ArrayList<>();
                for (Ingredient ingredient : recipe.getIngredients()) {
                    ItemStack[] alternatives = ingredient.getItems();
                    if (alternatives.length > 0) ingredients.add(alternatives[0].getHoverName().getString());
                }
                if (!ingredients.isEmpty()) description.append(". ").append(tr("ingredients")).append(": ").append(String.join(", ", ingredients));
            }
            LegacySpeech.speak(description.toString());
        } else {
            Component label = widget.getMessage();
            LegacySpeech.speak(tr("variant_item", buttons.indexOf(widget) + 1, buttons.size()) + ". " + label.getString());
        }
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
            if (button.visible && button.active) visible.add(button);
        }
        return visible;
    }

    private static void toggle(Screen screen, RecipeBookComponent book) {
        book.toggleVisibility();
        RecipeAccess.Container container = (RecipeAccess.Container) screen;
        container.mcaccess$setLeft(book.updateScreenPosition(screen.width < 379, screen.width, container.mcaccess$imageWidth()));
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
