package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;

import com.github.lostcra.mcaccessibility.mixin.AccessorAbstractContainerScreen;
import com.github.lostcra.mcaccessibility.mixin.AccessorStonecutterScreen;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SelectableRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.List;

public final class StonecutterNavigator {
    private static boolean active = false;
    private static int selectedIndex = 0;

    private StonecutterNavigator() {}

    public static void reset() {
        active = false;
        selectedIndex = 0;
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean hasRecipes(StonecutterScreen screen) {
        StonecutterMenu menu = screen.getMenu();
        return ((AccessorStonecutterScreen) screen).mcaccess$isDisplayRecipes() && menu.getNumberOfVisibleRecipes() > 0;
    }

    public static void toggleFocus(StonecutterScreen screen) {
        if (active) {
            exitRecipes(screen);
        } else {
            enterRecipes(screen);
        }
    }

    public static void enterRecipes(StonecutterScreen screen) {
        StonecutterMenu menu = screen.getMenu();
        int total = menu.getNumberOfVisibleRecipes();
        if (!((AccessorStonecutterScreen) screen).mcaccess$isDisplayRecipes() || total <= 0) {
            SpeechEngine.getInstance().speak(tr("mcaccessibility.stonecutter.empty"), true);
            return;
        }

        active = true;
        int currentSelected = menu.getSelectedRecipeIndex();
        selectedIndex = (currentSelected >= 0 && currentSelected < total) ? currentSelected : 0;
        syncScroll(screen, selectedIndex);

        StringBuilder sb = new StringBuilder();
        sb.append(tr("mcaccessibility.stonecutter.entered", total)).append(". ");
        sb.append(buildRecipeText(screen, selectedIndex));
        SpeechEngine.getInstance().speak(sb.toString(), true);
    }

    public static void exitRecipes(StonecutterScreen screen) {
        active = false;
        SpeechEngine.getInstance().speak(tr("mcaccessibility.recipe_book.returned_to_inventory"), true);
        InventoryNavigator.repeatCurrentNoInterrupt(screen);
    }

    public static boolean handleKeyPressed(StonecutterScreen screen, KeyEvent event) {
        StonecutterMenu menu = screen.getMenu();
        int total = menu.getNumberOfVisibleRecipes();
        if (total <= 0) {
            exitRecipes(screen);
            return true;
        }

        int key = event.key();

        if (event.isCycleFocus() || key == InputConstants.KEY_TAB) {
            active = false;
            InventoryNavigator.moveFromVirtualBlock(screen, "stonecutter_recipes", !event.hasShiftDown());
            return true;
        }

        selectedIndex = Math.max(0, Math.min(selectedIndex, total - 1));

        if (event.isLeft() || key == InputConstants.KEY_LEFT) {
            selectedIndex = (selectedIndex - 1 + total) % total;
            syncScroll(screen, selectedIndex);
            SpeechEngine.getInstance().speak(buildRecipeText(screen, selectedIndex), true);
            return true;
        }

        if (event.isRight() || key == InputConstants.KEY_RIGHT) {
            selectedIndex = (selectedIndex + 1) % total;
            syncScroll(screen, selectedIndex);
            SpeechEngine.getInstance().speak(buildRecipeText(screen, selectedIndex), true);
            return true;
        }

        if (event.isUp() || key == InputConstants.KEY_UP) {
            if (selectedIndex - 4 >= 0) {
                selectedIndex -= 4;
            } else {
                int col = selectedIndex % 4;
                int lastRowIdx = ((total - 1) / 4) * 4 + col;
                if (lastRowIdx >= total) {
                    lastRowIdx -= 4;
                }
                selectedIndex = Math.max(0, lastRowIdx);
            }
            syncScroll(screen, selectedIndex);
            SpeechEngine.getInstance().speak(buildRecipeText(screen, selectedIndex), true);
            return true;
        }

        if (event.isDown() || key == InputConstants.KEY_DOWN) {
            if (selectedIndex + 4 < total) {
                selectedIndex += 4;
            } else {
                selectedIndex = selectedIndex % 4;
                if (selectedIndex >= total) {
                    selectedIndex = total - 1;
                }
            }
            syncScroll(screen, selectedIndex);
            SpeechEngine.getInstance().speak(buildRecipeText(screen, selectedIndex), true);
            return true;
        }

        if (key == InputConstants.KEY_R || event.keycode() == InputConstants.KEYCODE_R) {
            SpeechEngine.getInstance().speak(buildRecipeText(screen, selectedIndex), true);
            return true;
        }

        if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.player != null && mc.gameMode != null) {
                if (menu.clickMenuButton(mc.player, selectedIndex)) {
                    mc.gameMode.handleInventoryButtonClick(menu.containerId, selectedIndex);
                    ItemStack result = getRecipeResultStack(screen, selectedIndex);
                    String name = result.isEmpty() ? "" : result.getHoverName().getString();
                    SpeechEngine.getInstance().speak(tr("mcaccessibility.stonecutter.selected", name), true);
                }
            }
            return true;
        }

        return false;
    }

    private static void syncScroll(StonecutterScreen screen, int index) {
        AccessorStonecutterScreen acc = (AccessorStonecutterScreen) screen;
        int startIndex = acc.mcaccess$getStartIndex();
        int row = index / 4;
        int startRow = startIndex / 4;

        if (row < startRow) {
            startRow = row;
        } else if (row >= startRow + 3) {
            startRow = row - 2;
        }

        int offscreenRows = Math.max(0, acc.mcaccess$getOffscreenRows());
        startRow = Mth.clamp(startRow, 0, offscreenRows);
        acc.mcaccess$setStartIndex(startRow * 4);
        if (offscreenRows > 0) {
            acc.mcaccess$setScrollOffs((float) startRow / (float) offscreenRows);
        } else {
            acc.mcaccess$setScrollOffs(0.0f);
        }
    }

    private static String buildRecipeText(StonecutterScreen screen, int index) {
        StonecutterMenu menu = screen.getMenu();
        int total = menu.getNumberOfVisibleRecipes();
        ItemStack stack = getRecipeResultStack(screen, index);

        ItemStack input = menu.getSlot(StonecutterMenu.INPUT_SLOT).getItem();
        String availability = menu.getSelectedRecipeIndex() == index
                ? tr("mcaccessibility.stonecutter.is_selected") : CraftingNarration.availability(true);
        return CraftingNarration.describe(CraftingNarration.tr("position", index + 1, total),
                CraftingNarration.resultName(stack), availability,
                !input.isEmpty() && AccessibilityConfig.get().isDetailedTooltips()
                        ? input.getHoverName().getString() : "");
    }

    private static ItemStack getRecipeResultStack(StonecutterScreen screen, int index) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) return ItemStack.EMPTY;
        SelectableRecipe.SingleInputSet<StonecutterRecipe> recipes = screen.getMenu().getVisibleRecipes();
        List<SelectableRecipe.SingleInputEntry<StonecutterRecipe>> entries = recipes.entries();
        if (index < 0 || index >= entries.size()) return ItemStack.EMPTY;
        ContextMap context = SlotDisplayContext.fromLevel(mc.level);
        return entries.get(index).recipe().optionDisplay().resolveForFirstStack(context);
    }

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }
}
