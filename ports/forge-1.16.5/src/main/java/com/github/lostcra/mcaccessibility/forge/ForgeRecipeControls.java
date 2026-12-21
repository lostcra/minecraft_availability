package com.github.lostcra.mcaccessibility.forge;

import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility.Control;
import com.github.lostcra.mcaccessibility.navigation.InventorySections.Section;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.recipebook.RecipeBookGui;
import net.minecraft.client.gui.recipebook.RecipeBookPage;
import net.minecraft.client.gui.recipebook.RecipeTabToggleWidget;
import net.minecraft.client.gui.recipebook.RecipeWidget;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.screen.inventory.CreativeScreen;
import net.minecraft.client.gui.widget.ToggleWidget;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.client.gui.widget.button.ImageButton;
import net.minecraft.item.ItemGroup;
import net.minecraft.util.ResourceLocation;

final class ForgeRecipeControls {
    private ForgeRecipeControls() {}

    static boolean isToggle(Widget widget) {
        if (!(widget instanceof ImageButton)) return false;
        ResourceLocation texture = ForgeUi.get(Fields.IMAGE, widget);
        return texture != null && texture.getPath().endsWith("/recipe_button.png");
    }

    static void add(ContainerScreen<?> screen, Map<Section, List<Control>> groups, BiConsumer<Rectangle, Integer> click) {
        if (screen instanceof CreativeScreen) {
            List<Control> tabs = groups.computeIfAbsent(Section.TABS, unused -> new ArrayList<>());
            int current = ((CreativeScreen) screen).getSelectedTab();
            int page = current >= 0 && current < ItemGroup.TABS.length && ItemGroup.TABS[current] != null
                    ? ItemGroup.TABS[current].getTabPage() : 0;
            for (ItemGroup tab : ItemGroup.TABS) {
                if (tab == null || tab.getTabPage() != page) continue;
                int x = screen.getGuiLeft() + (tab.isAlignedRight() ? 146 : 28 * tab.getColumn());
                Rectangle bounds = new Rectangle(x, screen.getGuiTop() + (tab.isTopRow() ? -26 : screen.getYSize() + 1), 27, 24);
                append(tabs, "creative." + tab.getId(), bounds, tab.getDisplayName().getString(), click);
            }
        }
        RecipeBookGui book = findBook(screen);
        if (book == null || !book.isVisible()) return;
        List<Control> tabs = groups.computeIfAbsent(Section.TABS, unused -> new ArrayList<>());
        List<RecipeTabToggleWidget> tabWidgets = ForgeUi.get(Fields.TABS, book);
        for (RecipeTabToggleWidget tab : tabWidgets) {
            if (tab.visible) {
                String category = tab.getCategory().name().toLowerCase(Locale.ROOT);
                String key = "inventory.recipe_category." + category.substring(category.lastIndexOf('_') + 1);
                append(tabs, "recipe.tab." + category, bounds(tab), ForgeSpeech.tr(key), click);
            }
        }
        List<Control> recipes = groups.computeIfAbsent(Section.RECIPES, unused -> new ArrayList<>());
        ToggleWidget filter = ForgeUi.get(Fields.FILTER, book);
        if (filter != null && filter.visible) append(recipes, "recipe.filter", bounds(filter), ForgeSpeech.tr("inventory.recipe_filter"), click);
        RecipeBookPage page = ForgeUi.get(Fields.PAGE, book);
        List<RecipeWidget> rows = ForgeUi.get(Fields.RECIPES, page);
        for (int i = 0; i < rows.size(); i++) {
            RecipeWidget row = rows.get(i);
            if (row.visible && row.getCollection() != null) {
                Rectangle bounds = bounds(row);
                Supplier<String> describe = () -> ForgeSpeech.item(row.getRecipe().getResultItem());
                recipes.add(new Control("recipe." + i, bounds, describe, describe,
                        () -> click.accept(bounds, 0), () -> click.accept(bounds, 1)));
            }
        }
        ToggleWidget first = ForgeUi.get(Fields.FIRST_ARROW, page);
        ToggleWidget second = ForgeUi.get(Fields.SECOND_ARROW, page);
        if (first != null && second != null) {
            if (first.x > second.x) {
                ToggleWidget swap = first;
                first = second;
                second = swap;
            }
            if (first.visible) append(recipes, "recipe.previous", bounds(first), ForgeSpeech.tr("inventory.recipe_previous"), click);
            if (second.visible) append(recipes, "recipe.next", bounds(second), ForgeSpeech.tr("inventory.recipe_next"), click);
        }
    }

    private static RecipeBookGui findBook(ContainerScreen<?> screen) {
        for (Class<?> type = screen.getClass(); ContainerScreen.class.isAssignableFrom(type); type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (!RecipeBookGui.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                return ForgeUi.get(field, screen);
            }
        }
        return null;
    }

    private static void append(List<Control> controls, String key, Rectangle bounds, String name,
                               BiConsumer<Rectangle, Integer> click) {
        controls.add(new Control(key, bounds, () -> name, () -> name, () -> click.accept(bounds, 0), () -> click.accept(bounds, 1)));
    }

    private static Rectangle bounds(Widget widget) {
        return new Rectangle(widget.x, widget.y, widget.getWidth(), widget.getHeight());
    }

    private static Field byType(Class<?> owner, Class<?> type, int index) {
        List<Field> matches = new ArrayList<>();
        for (Field field : owner.getDeclaredFields()) if (field.getType() == type) matches.add(field);
        Field field = matches.get(index);
        field.setAccessible(true);
        return field;
    }

    private static Field listOf(Class<?> owner, Class<?> element) {
        for (Field field : owner.getDeclaredFields()) {
            if (field.getType() == List.class && field.getGenericType().getTypeName().contains(element.getName())) {
                field.setAccessible(true);
                return field;
            }
        }
        throw new IllegalStateException(owner.getName() + ": " + element.getName());
    }

    private static final class Fields {
        static final Field IMAGE = byType(ImageButton.class, ResourceLocation.class, 0);
        static final Field TABS = listOf(RecipeBookGui.class, RecipeTabToggleWidget.class);
        static final Field FILTER = byType(RecipeBookGui.class, ToggleWidget.class, 0);
        static final Field PAGE = byType(RecipeBookGui.class, RecipeBookPage.class, 0);
        static final Field RECIPES = listOf(RecipeBookPage.class, RecipeWidget.class);
        static final Field FIRST_ARROW = byType(RecipeBookPage.class, ToggleWidget.class, 0);
        static final Field SECOND_ARROW = byType(RecipeBookPage.class, ToggleWidget.class, 1);
    }
}
