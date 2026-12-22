package com.github.lostcra.mcaccessibility.navigation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;

public final class InventoryExtensions {
    private static final List<Section> SECTIONS = new ArrayList<>();

    private InventoryExtensions() {}

    public static void register(Section section) {
        if (find(section.id()) != null) throw new IllegalArgumentException("Duplicate section " + section.id());
        SECTIONS.add(section);
    }

    static List<Section> available(AbstractContainerScreen<?> screen) {
        return SECTIONS.stream().filter(section -> section.available(screen)).toList();
    }

    static Section find(String id) {
        for (Section section : SECTIONS) if (section.id().equals(id)) return section;
        return null;
    }

    public static boolean capturesKeyboard(AbstractContainerScreen<?> screen) {
        for (Section section : SECTIONS) if (section.capturesKeyboard(screen)) return true;
        return false;
    }

    public interface Section {
        String id();
        String title();
        boolean available(AbstractContainerScreen<?> screen);
        void enter(AbstractContainerScreen<?> screen);
        boolean key(AbstractContainerScreen<?> screen, KeyEvent event);
        void draw(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics);
        default boolean capturesKeyboard(AbstractContainerScreen<?> screen) { return false; }
        default boolean keyOnItem(ItemStack stack, KeyEvent event) { return false; }
    }
}
