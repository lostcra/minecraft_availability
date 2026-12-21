package com.github.lostcra.mcaccessibility.navigation;

public final class InventorySections {
    public enum Section { ITEMS, HOTBAR, CRAFTING, EQUIPMENT, TABS, RECIPES, CONTAINER, CONTROLS }

    private InventorySections() {}

    public static Section playerSlot(int menuIndex) {
        if (menuIndex <= 4) return Section.CRAFTING;
        if (menuIndex <= 8 || menuIndex == 45) return Section.EQUIPMENT;
        if (menuIndex >= 36 && menuIndex <= 44) return Section.HOTBAR;
        return Section.ITEMS;
    }
}
