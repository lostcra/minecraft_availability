package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.integration.AccessibilityAddons;
import com.github.lostcra.mcaccessibility.mixin.AccessorAbstractContainerScreen;
import com.github.lostcra.mcaccessibility.mixin.AccessorAnvilScreen;
import com.github.lostcra.mcaccessibility.mixin.AccessorCreativeModeInventoryScreen;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.NonInteractiveResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.CreativeModeTabs;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class InventoryNavigator {
    public enum BlockType {
        SLOTS,
        RECIPE_BOOK,
        STONECUTTER_RECIPES,
        WORKSTATION_OPTIONS,
        ANVIL_NAME,
        CREATIVE_TABS,
        CREATIVE_SEARCH,
        ADDON
    }

    public record NavBlock(String id, String label, BlockType type, List<Slot> slots) {}

    private static int selectedIndex = 0;
    private static String currentBlockId = null;
    private static final Map<String, Integer> lastSlotByBlock = new HashMap<>();
    private static WeakReference<AbstractContainerScreen<?>> openScreen = new WeakReference<>(null);
    private static WeakReference<Slot> lastAnnouncedSlotRef = new WeakReference<>(null);
    private static boolean keyboardFocus;
    private static boolean shiftPressedAlone = false;
    private static final String ANVIL_NAME_BLOCK = "anvil_name";
    private static final String CREATIVE_TABS_BLOCK = "creative_tabs";
    private static final String CREATIVE_SEARCH_BLOCK = "creative_search";

    public static void onScreenOpened(AbstractContainerScreen<?> screen) {
        if (openScreen.get() == screen) return;
        openScreen = new WeakReference<>(screen);
        lastAnnouncedSlotRef = new WeakReference<>(null);
        selectedIndex = -1;
        currentBlockId = null;
        keyboardFocus = AccessibilityConfig.get().isKeyboardInventoryNav();
        lastSlotByBlock.clear();
        shiftPressedAlone = false;
        RecipeBookNavigator.reset();
        StonecutterNavigator.reset();
        WorkstationOptions.reset();
        if (screen instanceof CreativeModeInventoryScreen creative && keyboardFocus) {
            currentBlockId = CREATIVE_TABS_BLOCK;
            clearCreativeSearchFocus(creative);
            announceCreativeTab();
            return;
        }
        String screenTitle = screen.getTitle().getString();
        String title = I18n.get("mcaccessibility.inventory.container", screenTitle);
        AbstractContainerMenu menu = screen.getMenu();
        if (menu != null && !menu.slots.isEmpty()) {
            for (NavBlock block : getBlocks(screen, menu)) {
                if (block.type() == BlockType.SLOTS) {
                    Slot initialSlot = block.slots().getFirst();
                    selectSlot(menu, block, initialSlot);
                    lastAnnouncedSlotRef = new WeakReference<>(initialSlot);
                    announceSlot(screen, initialSlot, true, title);
                    return;
                }
            }
        }
        if (AccessibilityConfig.get().isInventoryNarrationEnabled()) {
            SpeechEngine.getInstance().speak(title, true);
        }
    }

    public static void onMouseMovedOverSlot(AbstractContainerScreen<?> screen, Slot slot) {
        if (keyboardFocus && openScreen.get() == screen && !isVirtualFocusActive(screen)) {
            keyboardFocus = false;
            selectMouseSlot(screen, slot);
        }
    }

    public static void onMouseClickedSlot(AbstractContainerScreen<?> screen, Slot slot) {
        if (slot == null) return;
        keyboardFocus = false;
        if (openScreen.get() == screen && !isVirtualFocusActive(screen)) selectMouseSlot(screen, slot);
    }

    public static Slot getKeyboardFocus(AbstractContainerScreen<?> screen) {
        AccessibilityConfig config = AccessibilityConfig.get();
        return openScreen.get() == screen && keyboardFocus && config.isMasterEnabled()
                && config.isKeyboardInventoryNav() && !isVirtualFocusActive(screen)
                ? getSelectedSlot(screen.getMenu()) : null;
    }

    private static boolean isVirtualFocusActive(AbstractContainerScreen<?> screen) {
        return addonFocus(screen) != null
                || (screen instanceof AbstractRecipeBookScreen<?> && RecipeBookNavigator.isActive())
                || (screen instanceof StonecutterScreen && StonecutterNavigator.isActive())
                || WorkstationOptions.hasFocus(screen)
                || (screen instanceof CreativeModeInventoryScreen creative
                    && (hasCreativeTabsFocus(creative) || hasCreativeSearchFocus(creative)))
                || (screen instanceof AnvilScreen && screen.getFocused() instanceof EditBox);
    }

    private static InventoryExtensions.Section addonFocus(AbstractContainerScreen<?> screen) {
        if (!keyboardFocus || openScreen.get() != screen) return null;
        InventoryExtensions.Section section = InventoryExtensions.find(currentBlockId);
        return section != null && section.available(screen) ? section : null;
    }

    public static boolean addonKey(AbstractContainerScreen<?> screen, KeyEvent event) {
        if (!AccessibilityConfig.get().isInventoryNarrationEnabled()) return false;
        InventoryExtensions.Section section = addonFocus(screen);
        if (section != null) return section.key(screen, event);
        Slot slot = getKeyboardFocus(screen);
        if (slot != null && slot.hasItem()) {
            for (InventoryExtensions.Section candidate : InventoryExtensions.available(screen)) {
                if (candidate.keyOnItem(slot.getItem(), event)) return true;
            }
        }
        return false;
    }

    public static void drawAddonFocus(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled() || !config.isInventoryNarrationEnabled() || !config.isKeyboardInventoryNav()) return;
        InventoryExtensions.Section section = addonFocus(screen);
        if (section != null) section.draw(screen, graphics);
    }

    public static boolean hasCreativeTabsFocus(CreativeModeInventoryScreen screen) {
        return keyboardFocus && openScreen.get() == screen && CREATIVE_TABS_BLOCK.equals(currentBlockId)
                && AccessibilityConfig.get().isKeyboardInventoryNav();
    }

    public static boolean hasCreativeSearchFocus(CreativeModeInventoryScreen screen) {
        EditBox search = ((AccessorCreativeModeInventoryScreen) screen).mcaccess$getSearchBox();
        return search != null && search.visible && search.isFocused();
    }

    public static void clearCreativeSearchFocus(CreativeModeInventoryScreen screen) {
        EditBox search = ((AccessorCreativeModeInventoryScreen) screen).mcaccess$getSearchBox();
        if (search == null) return;
        search.setCanLoseFocus(true);
        search.setFocused(false);
        if (screen.getFocused() == search) screen.setFocused(null);
    }

    public static void onCreativeTabChanged(CreativeModeInventoryScreen screen, boolean keepTabsFocus) {
        if (openScreen.get() != screen) return;
        lastSlotByBlock.clear();
        lastAnnouncedSlotRef.clear();
        selectedIndex = -1;
        keyboardFocus = keepTabsFocus;
        currentBlockId = keepTabsFocus ? CREATIVE_TABS_BLOCK : null;
        if (keepTabsFocus) clearCreativeSearchFocus(screen);
        announceCreativeTab();
    }

    public static void announceCreativeTab() {
        if (AccessibilityConfig.get().isInventoryNarrationEnabled()) {
            SpeechEngine.getInstance().speak(I18n.get("mcaccessibility.navigation.tab",
                    AccessorCreativeModeInventoryScreen.mcaccess$getSelectedTab().getDisplayName().getString()), true);
        }
    }

    public static boolean hasCreativeResults(CreativeModeInventoryScreen screen) {
        return ((AccessorAbstractContainerScreen) screen).mcaccess$getMenu().slots.stream()
                .anyMatch(slot -> !(slot.container instanceof Inventory) && slot.isActive() && slot.hasItem());
    }

    public static void onCreativeCatalogScrolled(CreativeModeInventoryScreen screen) {
        AbstractContainerMenu menu = ((AccessorAbstractContainerScreen) screen).mcaccess$getMenu();
        Slot selected = getSelectedSlot(menu);
        if (selected == null || (!(selected.container instanceof Inventory) && !selected.hasItem())) {
            for (NavBlock block : getBlocks(screen, menu)) {
                if ("container".equals(block.id())) {
                    keyboardFocus = true;
                    focusSlot(screen, menu, block, block.slots().getFirst(), "");
                    return;
                }
            }
        }
        repeatCurrent(screen);
    }

    public static void onSlotHoverChanged(AbstractContainerScreen<?> screen, Slot newSlot) {
        if (getKeyboardFocus(screen) != null || isVirtualFocusActive(screen)) return;
        if (newSlot == lastAnnouncedSlotRef.get()) return;
        lastAnnouncedSlotRef = new WeakReference<>(newSlot);
        if (newSlot != null && newSlot.isActive() && openScreen.get() == screen) {
            selectMouseSlot(screen, newSlot);
            announceSlot(screen, newSlot, true);
        }
    }

    private static void selectMouseSlot(AbstractContainerScreen<?> screen, Slot slot) {
        AbstractContainerMenu menu = screen.getMenu();
        NavBlock owner = findBlockForSlot(getBlocks(screen, menu), slot);
        if (owner != null) selectSlot(menu, owner, slot);
    }

    public static void navigate(AbstractContainerScreen<?> screen, int dirX, int dirY) {
        onScreenOpened(screen);
        keyboardFocus = true;
        AbstractContainerMenu menu = screen.getMenu();
        if (menu == null || menu.slots.isEmpty()) return;

        List<NavBlock> blocks = getBlocks(screen, menu);
        Slot currentSlot = getSelectedSlot(menu);
        NavBlock block = findBlockForSlot(blocks, currentSlot);
        if (block == null) {
            for (NavBlock candidate : blocks) {
                if (candidate.type() == BlockType.SLOTS) {
                    focusSlot(screen, menu, candidate, candidate.slots().getFirst(), candidate.label());
                    return;
                }
            }
            return;
        }

        boolean irregularLayout = ("container".equals(block.id()) && !(menu instanceof ChestMenu))
                || "crafting".equals(block.id())
                || "armor_offhand".equals(block.id());
        Slot targetSlot = SlotNavigation.findNeighbor(block.slots(), currentSlot, dirX, dirY,
                irregularLayout, slot -> slot.x, slot -> slot.y);
        NavBlock targetBlock = block;
        if (targetSlot == null && dirY != 0) {
            List<Slot> adjacent = new ArrayList<>();
            for (NavBlock candidate : blocks) {
                if (candidate != block && candidate.type() == BlockType.SLOTS) {
                    adjacent.addAll(candidate.slots());
                }
            }
            targetSlot = SlotNavigation.findNeighbor(adjacent, currentSlot, dirX, dirY,
                    true, slot -> slot.x, slot -> slot.y);
            targetBlock = findBlockForSlot(blocks, targetSlot);
        }
        if (targetSlot != null && targetBlock != null) {
            focusSlot(screen, menu, targetBlock, targetSlot, targetBlock == block ? "" : targetBlock.label());
        } else if (AccessibilityConfig.get().isInventoryNarrationEnabled()) {
            SpeechEngine.getInstance().speak(tr("mcaccessibility.inventory.edge"), true);
        }
    }

    public static void cycleBlock(AbstractContainerScreen<?> screen, boolean forward) {
        onScreenOpened(screen);
        AbstractContainerMenu menu = screen.getMenu();
        if (menu == null || menu.slots.isEmpty()) return;

        List<NavBlock> blocks = getBlocks(screen, menu);
        if (blocks.isEmpty()) return;
        if (screen instanceof CreativeModeInventoryScreen creative && hasCreativeSearchFocus(creative)) {
            currentBlockId = CREATIVE_SEARCH_BLOCK;
        }

        int currentIdx = -1;
        for (int i = 0; i < blocks.size(); i++) {
            if (blocks.get(i).id().equals(currentBlockId)) {
                currentIdx = i;
                break;
            }
        }
        if (currentIdx < 0 && selectedIndex >= 0 && selectedIndex < menu.slots.size()) {
            NavBlock owner = findBlockForSlot(blocks, menu.slots.get(selectedIndex));
            if (owner != null) {
                currentIdx = blocks.indexOf(owner);
            }
        }
        if (currentIdx < 0) currentIdx = forward ? -1 : 0;

        int nextIdx = forward
                ? (currentIdx + 1) % blocks.size()
                : (currentIdx - 1 + blocks.size()) % blocks.size();

        enterBlock(screen, menu, blocks.get(nextIdx), forward);
    }

    public static void moveFromVirtualBlock(AbstractContainerScreen<?> screen, String virtualBlockId, boolean forward) {
        AbstractContainerMenu menu = screen.getMenu();
        if (menu == null || menu.slots.isEmpty()) return;

        List<NavBlock> blocks = getBlocks(screen, menu);
        if (blocks.isEmpty()) return;

        int currentIdx = -1;
        for (int i = 0; i < blocks.size(); i++) {
            if (blocks.get(i).id().equals(virtualBlockId)) {
                currentIdx = i;
                break;
            }
        }
        if (currentIdx < 0) currentIdx = forward ? -1 : 0;

        int nextIdx = forward
                ? (currentIdx + 1) % blocks.size()
                : (currentIdx - 1 + blocks.size()) % blocks.size();

        enterBlock(screen, menu, blocks.get(nextIdx), forward);
    }

    public static void leaveAnvilName(AnvilScreen screen, boolean forward) {
        screen.setFocused(null);
        moveFromVirtualBlock(screen, ANVIL_NAME_BLOCK, forward);
    }

    private static void enterBlock(AbstractContainerScreen<?> screen, AbstractContainerMenu menu,
                                   NavBlock target, boolean forward) {
        currentBlockId = target.id();
        keyboardFocus = true;

        if (screen instanceof CreativeModeInventoryScreen creative) {
            if (target.type() == BlockType.CREATIVE_SEARCH) {
                EditBox search = ((AccessorCreativeModeInventoryScreen) creative).mcaccess$getSearchBox();
                if (search != null) {
                    creative.setFocused(search);
                    search.setFocused(true);
                    if (AccessibilityConfig.get().isInventoryNarrationEnabled()) {
                        SpeechEngine.getInstance().speak(search.getMessage().getString()
                                + (search.getValue().isBlank() ? "" : ". " + search.getValue()), true);
                    }
                }
                return;
            }
            clearCreativeSearchFocus(creative);
            if (target.type() == BlockType.CREATIVE_TABS) {
                announceCreativeTab();
                return;
            }
        }

        if (target.type() == BlockType.RECIPE_BOOK && screen instanceof AbstractRecipeBookScreen<?> rbs) {
            RecipeBookNavigator.enterRecipeBook(rbs, forward);
            return;
        }
        if (target.type() == BlockType.STONECUTTER_RECIPES && screen instanceof StonecutterScreen sc) {
            StonecutterNavigator.enterRecipes(sc);
            return;
        }
        if (target.type() == BlockType.WORKSTATION_OPTIONS) {
            WorkstationOptions.enter(screen);
            return;
        }
        if (target.type() == BlockType.ANVIL_NAME && screen instanceof AnvilScreen anvil) {
            anvil.setFocused(((AccessorAnvilScreen) anvil).mcaccess$getNameBox());
            return;
        }
        if (target.type() == BlockType.ADDON) {
            screen.setFocused(null);
            InventoryExtensions.find(target.id()).enter(screen);
            return;
        }

        if (target.slots().isEmpty()) return;
        Slot targetSlot = target.slots().get(0);
        Integer savedMenuIdx = lastSlotByBlock.get(target.id());
        if (savedMenuIdx != null && savedMenuIdx >= 0 && savedMenuIdx < menu.slots.size()) {
            Slot savedSlot = menu.slots.get(savedMenuIdx);
            if (target.slots().contains(savedSlot)) {
                targetSlot = savedSlot;
            }
        }

        focusSlot(screen, menu, target, targetSlot, target.label());
    }

    private static void focusSlot(AbstractContainerScreen<?> screen, AbstractContainerMenu menu, NavBlock block,
                                  Slot slot, String prefix) {
        selectSlot(menu, block, slot);
        lastAnnouncedSlotRef = new WeakReference<>(slot);
        announceSlot(screen, slot, true, "hotbar".equals(block.id()) ? "" : prefix);
    }

    private static void selectSlot(AbstractContainerMenu menu, NavBlock block, Slot slot) {
        selectedIndex = menu.slots.indexOf(slot);
        currentBlockId = block.id();
        lastSlotByBlock.put(currentBlockId, selectedIndex);
    }

    private static Slot getSelectedSlot(AbstractContainerMenu menu) {
        if (menu == null || selectedIndex < 0 || selectedIndex >= menu.slots.size()) return null;
        Slot slot = menu.slots.get(selectedIndex);
        return slot.isActive() ? slot : null;
    }

    private static List<NavBlock> getBlocks(AbstractContainerScreen<?> screen, AbstractContainerMenu menu) {
        List<NavBlock> blocks = new ArrayList<>();
        List<Slot> hotbar = new ArrayList<>();
        Comparator<Slot> byPos = Comparator.comparingInt((Slot s) -> s.y).thenComparingInt(s -> s.x);
        boolean creativeInventory = screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen();
        Slot trash = creativeInventory
                ? ((AccessorCreativeModeInventoryScreen) screen).mcaccess$getDestroyItemSlot() : null;
        if (screen instanceof CreativeModeInventoryScreen) {
            blocks.add(new NavBlock(CREATIVE_TABS_BLOCK, "", BlockType.CREATIVE_TABS, List.of()));
            if (AccessorCreativeModeInventoryScreen.mcaccess$getSelectedTab() == CreativeModeTabs.searchTab()) {
                blocks.add(new NavBlock(CREATIVE_SEARCH_BLOCK, "", BlockType.CREATIVE_SEARCH, List.of()));
            }
        }

        if (screen instanceof InventoryScreen || menu instanceof InventoryMenu || creativeInventory) {
            List<Slot> inventorySlots = new ArrayList<>();
            List<Slot> craftingSlots = new ArrayList<>();
            List<Slot> armorOffhandSlots = new ArrayList<>();

            for (Slot slot : menu.slots) {
                if (!slot.isActive() || (creativeInventory && (slot == trash || slot.x < 0 || slot.y < 0))) continue;
                if (slot.container instanceof Inventory) {
                    int cSlot = slot.getContainerSlot();
                    if (Inventory.isHotbarSlot(cSlot)) {
                        hotbar.add(slot);
                    } else if (cSlot >= 36) {
                        armorOffhandSlots.add(slot);
                    } else {
                        inventorySlots.add(slot);
                    }
                } else {
                    craftingSlots.add(slot);
                }
            }

            inventorySlots.sort(byPos);
            craftingSlots.sort(byPos);
            armorOffhandSlots.sort(byPos);

            if (!inventorySlots.isEmpty()) {
                blocks.add(new NavBlock("inventory", tr("mcaccessibility.block.inventory"), BlockType.SLOTS, inventorySlots));
            }
            if (!craftingSlots.isEmpty()) {
                blocks.add(new NavBlock("crafting", tr("mcaccessibility.block.crafting"), BlockType.SLOTS, craftingSlots));
            }
            if (screen instanceof AbstractRecipeBookScreen<?>) addRecipeBookBlock(blocks);
            if (!armorOffhandSlots.isEmpty()) {
                blocks.add(new NavBlock("armor_offhand", tr("mcaccessibility.block.armor_offhand"), BlockType.SLOTS, armorOffhandSlots));
            }
        } else {
            List<Slot> containerSlots = new ArrayList<>();
            List<Slot> inventorySlots = new ArrayList<>();

            for (Slot slot : menu.slots) {
                if (!slot.isActive()) continue;
                if (slot.container instanceof Inventory) {
                    if (Inventory.isHotbarSlot(slot.getContainerSlot())) {
                        hotbar.add(slot);
                    } else {
                        inventorySlots.add(slot);
                    }
                } else if (!(screen instanceof CreativeModeInventoryScreen) || slot.hasItem()) {
                    containerSlots.add(slot);
                }
            }

            containerSlots.sort(byPos);
            inventorySlots.sort(byPos);

            if (!containerSlots.isEmpty()) {
                blocks.add(new NavBlock("container", screen.getTitle().getString(), BlockType.SLOTS, containerSlots));
            }
            if (screen instanceof StonecutterScreen sc && StonecutterNavigator.hasRecipes(sc)) {
                blocks.add(new NavBlock("stonecutter_recipes", tr("mcaccessibility.block.stonecutter_recipes"), BlockType.STONECUTTER_RECIPES, List.of()));
            }
            if (WorkstationOptions.supports(screen)) {
                blocks.add(new NavBlock(WorkstationOptions.BLOCK_ID, WorkstationOptions.label(screen),
                        BlockType.WORKSTATION_OPTIONS, List.of()));
            }
            if (screen instanceof AnvilScreen anvil && anvil.getMenu().getSlot(0).hasItem()
                    && ((AccessorAnvilScreen) anvil).mcaccess$getNameBox() != null) {
                blocks.add(new NavBlock(ANVIL_NAME_BLOCK, tr("mcaccessibility.workstation.slot.anvil_name"),
                        BlockType.ANVIL_NAME, List.of()));
            }
            if (!inventorySlots.isEmpty()) {
                int position = screen instanceof AbstractRecipeBookScreen<?> ? 0 : blocks.size();
                blocks.add(position, new NavBlock("inventory", tr("mcaccessibility.block.inventory"), BlockType.SLOTS, inventorySlots));
            }
            if (screen instanceof AbstractRecipeBookScreen<?>) addRecipeBookBlock(blocks);
        }

        if (!hotbar.isEmpty()) {
            hotbar.sort(byPos);
            blocks.add(new NavBlock("hotbar", tr("mcaccessibility.block.hotbar"), BlockType.SLOTS, hotbar));
        }
        if (trash != null && trash.isActive() && menu.slots.contains(trash)) {
            blocks.add(new NavBlock("creative_trash", tr("inventory.binSlot"), BlockType.SLOTS, List.of(trash)));
        }

        if (AccessibilityConfig.get().isInventoryNarrationEnabled()) {
            for (InventoryExtensions.Section section : InventoryExtensions.available(screen)) {
                blocks.add(new NavBlock(section.id(), section.title(), BlockType.ADDON, List.of()));
            }
        }
        return blocks;
    }

    private static void addRecipeBookBlock(List<NavBlock> blocks) {
        blocks.add(new NavBlock("recipe_book", tr("mcaccessibility.recipe_book.opened"), BlockType.RECIPE_BOOK, List.of()));
    }

    private static NavBlock findBlockForSlot(List<NavBlock> blocks, Slot slot) {
        if (slot == null) return null;
        for (NavBlock block : blocks) {
            if (block.type() == BlockType.SLOTS && block.slots().contains(slot)) {
                return block;
            }
        }
        return null;
    }

    private static String tr(String key) {
        return I18n.get(key);
    }

    public static void interact(AbstractContainerScreen<?> screen, boolean quickMove) {
        interact(screen, quickMove, 0);
    }

    public static void interactSecondary(AbstractContainerScreen<?> screen) {
        interact(screen, false, 1);
    }

    private static void interact(AbstractContainerScreen<?> screen, boolean quickMove, int mouseButton) {
        onScreenOpened(screen);
        keyboardFocus = true;
        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();
        if (menu == null || menu.slots.isEmpty()) return;

        Slot slot = getSelectedSlot(menu);
        if (slot != null) {
            if (slot instanceof NonInteractiveResultSlot) {
                announceSlot(screen, slot, true);
                return;
            }
            ItemStack beforeStack = slot.getItem().copy();
            ItemStack carriedBefore = menu.getCarried().copy();

            ContainerInput inputType = quickMove ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP;
            acc.mcaccess$slotClicked(slot, slot.index, mouseButton, inputType);

            // Announce resulting action
            ItemStack carriedAfter = menu.getCarried();
            ItemStack afterStack = slot.getItem();

            if (quickMove) {
                int moved = beforeStack.getCount() - afterStack.getCount();
                if (moved > 0) {
                    SpeechEngine.getInstance().speak(I18n.get("mcaccessibility.inventory.quick_moved",
                            beforeStack.getHoverName().getString(), moved), true);
                } else {
                    announceSlot(screen, slot, true);
                }
            } else if (mouseButton == 1 && !carriedBefore.isEmpty() && afterStack.getCount() > beforeStack.getCount()) {
                SpeechEngine.getInstance().speak(
                        I18n.get("mcaccessibility.inventory.placed_one",
                                carriedBefore.getHoverName().getString(), afterStack.getCount()),
                        true
                );
            } else if (!carriedBefore.isEmpty() && carriedAfter.isEmpty()) {
                SpeechEngine.getInstance().speak(I18n.get("mcaccessibility.inventory.placed", carriedBefore.getHoverName().getString()), true);
            } else if (carriedBefore.isEmpty() && !carriedAfter.isEmpty()) {
                SpeechEngine.getInstance().speak(I18n.get("mcaccessibility.inventory.picked_up",
                        carriedAfter.getHoverName().getString(), carriedAfter.getCount()), true);
            } else {
                announceSlot(screen, slot, true);
            }
        }
    }

    public static void repeatCurrent(AbstractContainerScreen<?> screen) {
        announceSlot(screen, getSelectedSlot(screen.getMenu()), true);
    }

    public static void repeatCurrentNoInterrupt(AbstractContainerScreen<?> screen) {
        keyboardFocus = true;
        announceSlot(screen, getSelectedSlot(screen.getMenu()), false);
    }

    public static boolean supportsRecipePanel(AbstractContainerScreen<?> screen) {
        return screen instanceof AbstractRecipeBookScreen<?> || screen instanceof StonecutterScreen;
    }

    public static void toggleRecipePanel(AbstractContainerScreen<?> screen) {
        if (screen instanceof AbstractRecipeBookScreen<?> rbs) {
            RecipeBookNavigator.toggleFocus(rbs);
        } else if (screen instanceof StonecutterScreen sc) {
            StonecutterNavigator.toggleFocus(sc);
        }
    }

    public static void onShiftKeyPressed() {
        shiftPressedAlone = true;
    }

    public static void cancelShiftTap() {
        shiftPressedAlone = false;
    }

    public static void onShiftKeyReleased(AbstractContainerScreen<?> screen) {
        if (!shiftPressedAlone) return;
        shiftPressedAlone = false;
        if (screen == null || !supportsRecipePanel(screen)) return;
        if (screen instanceof AbstractRecipeBookScreen<?> rbs && RecipeBookNavigator.isSearchFocused(rbs)) {
            return;
        }
        toggleRecipePanel(screen);
    }

    public static void announceSlot(AbstractContainerScreen<?> screen, Slot slot, boolean interrupt) {
        announceSlot(screen, slot, interrupt, "");
    }

    private static void announceSlot(AbstractContainerScreen<?> screen, Slot slot, boolean interrupt, String prefix) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled() || !config.isInventoryNarrationEnabled()) return;
        if (slot == null) return;

        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();

        StringBuilder sb = new StringBuilder();
        if (!prefix.isEmpty()) sb.append(prefix).append(". ");
        String label = screen instanceof CreativeModeInventoryScreen
                && ((AccessorCreativeModeInventoryScreen) screen).mcaccess$getDestroyItemSlot() == slot
                ? tr("inventory.binSlot") : getSlotLabel(menu, slot);
        sb.append(label).append(". ");

        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            String name = stack.getHoverName().getString();
            sb.append(name);
            if (stack.getCount() > 1) {
                sb.append(", ").append(I18n.get("mcaccessibility.inventory.count", stack.getCount()));
            }

            if (config.isDetailedTooltips()) {
                Set<String> spoken = new HashSet<>();
                spoken.add(name.trim());
                try {
                    List<Component> tooltip = acc.mcaccess$getTooltip(stack);
                    if (tooltip != null && tooltip.size() > 1) {
                        for (int i = 1; i < tooltip.size(); i++) {
                            String line = EnchantmentNarration.tooltipLine(stack, tooltip.get(i));
                            if (!line.isEmpty()) {
                                sb.append(". ").append(line);
                                spoken.add(line);
                            }
                        }
                    }
                } catch (Throwable ignored) {}
                for (String line : AccessibilityAddons.collectItemNarration(stack)) {
                    if (!line.isEmpty() && spoken.add(line)) {
                        sb.append(". ").append(line);
                    }
                }
            }
        } else {
            sb.append(tr("mcaccessibility.inventory.empty"));
        }
        String status = WorkstationSlots.status(menu, slot);
        if (!status.isEmpty()) sb.append(". ").append(status);

        if (menu != null) {
            ItemStack carried = menu.getCarried();
            if (!carried.isEmpty()) {
                sb.append(". ").append(I18n.get("mcaccessibility.inventory.carried",
                        carried.getHoverName().getString(), carried.getCount()));
            }
        }

        SpeechEngine.getInstance().speak(sb.toString(), interrupt);
    }

    private static String getSlotLabel(AbstractContainerMenu menu, Slot slot) {
        int index = slot.getContainerSlot();
        if (slot.container instanceof Inventory) {
            if (Inventory.isHotbarSlot(index)) {
                return I18n.get("mcaccessibility.inventory.hotbar_slot", index + 1);
            }
            if (index >= 9 && index < 36) {
                return I18n.get("mcaccessibility.inventory.grid_slot", index / 9, index % 9 + 1);
            }
        } else if (menu instanceof ChestMenu) {
            return I18n.get("mcaccessibility.inventory.grid_slot", index / 9 + 1, index % 9 + 1);
        }
        String label = WorkstationSlots.label(menu, slot);
        return label.isEmpty() ? I18n.get("mcaccessibility.inventory.slot", index + 1) : label;
    }
}
