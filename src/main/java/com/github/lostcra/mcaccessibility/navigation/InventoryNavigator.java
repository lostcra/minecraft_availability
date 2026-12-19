package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.integration.AccessibilityAddons;
import com.github.lostcra.mcaccessibility.mixin.AccessorAbstractContainerScreen;
import com.github.lostcra.mcaccessibility.mixin.AccessorAnvilScreen;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.NonInteractiveResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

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
        ANVIL_NAME
    }

    public record NavBlock(String id, String label, BlockType type, List<Slot> slots) {}

    private static int selectedIndex = 0;
    private static String currentBlockId = null;
    private static final Map<String, Integer> lastSlotByBlock = new HashMap<>();
    private static WeakReference<Slot> lastAnnouncedSlotRef = new WeakReference<>(null);
    private static boolean shiftPressedAlone = false;
    private static final String ANVIL_NAME_BLOCK = "anvil_name";

    public static void onScreenOpened(AbstractContainerScreen<?> screen) {
        lastAnnouncedSlotRef = new WeakReference<>(null);
        selectedIndex = 0;
        currentBlockId = null;
        lastSlotByBlock.clear();
        shiftPressedAlone = false;
        RecipeBookNavigator.reset();
        StonecutterNavigator.reset();
        WorkstationOptions.reset();
        String screenTitle = screen.getTitle().getString();
        if (AccessibilityConfig.get().isInventoryNarrationEnabled()) {
            SpeechEngine.getInstance().speak(I18n.get("mcaccessibility.inventory.container", screenTitle), true);
        }

        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();
        if (menu != null && !menu.slots.isEmpty()) {
            List<NavBlock> blocks = getBlocks(screen, menu);
            Slot initialSlot = menu.slots.get(0);
            if (!blocks.isEmpty()) {
                for (NavBlock block : blocks) {
                    if (block.type() == BlockType.SLOTS && !block.slots().isEmpty()) {
                        currentBlockId = block.id();
                        initialSlot = block.slots().get(0);
                        break;
                    }
                }
            }
            int idx = menu.slots.indexOf(initialSlot);
            if (idx >= 0) {
                selectedIndex = idx;
                if (currentBlockId != null) {
                    lastSlotByBlock.put(currentBlockId, idx);
                }
            }
            acc.mcaccess$setHoveredSlot(initialSlot);
            announceSlot(screen, initialSlot, false);
        }
    }

    public static void onSlotHoverChanged(AbstractContainerScreen<?> screen, Slot newSlot) {
        if (!AccessibilityConfig.get().isInventoryNarrationEnabled()) return;
        if (newSlot != null && newSlot != lastAnnouncedSlotRef.get()) {
            lastAnnouncedSlotRef = new WeakReference<>(newSlot);
            AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
            AbstractContainerMenu menu = acc.mcaccess$getMenu();
            if (menu != null) {
                int idx = menu.slots.indexOf(newSlot);
                if (idx >= 0) {
                    selectedIndex = idx;
                    NavBlock owner = findBlockForSlot(getBlocks(screen, menu), newSlot);
                    if (owner != null) {
                        currentBlockId = owner.id();
                        lastSlotByBlock.put(currentBlockId, idx);
                    }
                }
            }
            announceSlot(screen, newSlot, true);
        }
    }

    public static void navigate(AbstractContainerScreen<?> screen, int dirX, int dirY) {
        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();
        if (menu == null || menu.slots.isEmpty()) return;

        List<NavBlock> blocks = getBlocks(screen, menu);
        Slot currentSlot = (selectedIndex >= 0 && selectedIndex < menu.slots.size())
                ? menu.slots.get(selectedIndex)
                : menu.slots.get(0);

        NavBlock block = findBlockById(blocks, currentBlockId);
        if (block == null || block.type() != BlockType.SLOTS || !block.slots().contains(currentSlot)) {
            block = findBlockForSlot(blocks, currentSlot);
        }

        List<Slot> blockSlots = (block != null && !block.slots().isEmpty()) ? block.slots() : menu.slots;
        if (block != null) {
            currentBlockId = block.id();
        }

        boolean irregularLayout = block != null && ("container".equals(block.id()) || "crafting".equals(block.id()));
        Slot targetSlot = findSpatialNeighbor(blockSlots, currentSlot, dirX, dirY, irregularLayout);
        int targetIndex = menu.slots.indexOf(targetSlot);
        if (targetIndex < 0) return;

        selectedIndex = targetIndex;
        if (currentBlockId != null) {
            lastSlotByBlock.put(currentBlockId, selectedIndex);
        }
        acc.mcaccess$setHoveredSlot(targetSlot);
        lastAnnouncedSlotRef = new WeakReference<>(targetSlot);
        announceSlot(screen, targetSlot, true);
    }

    public static void cycleBlock(AbstractContainerScreen<?> screen, boolean forward) {
        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();
        if (menu == null || menu.slots.isEmpty()) return;

        List<NavBlock> blocks = getBlocks(screen, menu);
        if (blocks.isEmpty()) return;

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
        if (currentIdx < 0) currentIdx = 0;

        int nextIdx = forward
                ? (currentIdx + 1) % blocks.size()
                : (currentIdx - 1 + blocks.size()) % blocks.size();

        enterBlock(screen, acc, menu, blocks.get(nextIdx), forward);
    }

    public static void moveFromVirtualBlock(AbstractContainerScreen<?> screen, String virtualBlockId, boolean forward) {
        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();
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
        if (currentIdx < 0) currentIdx = 0;

        int nextIdx = forward
                ? (currentIdx + 1) % blocks.size()
                : (currentIdx - 1 + blocks.size()) % blocks.size();

        enterBlock(screen, acc, menu, blocks.get(nextIdx), forward);
    }

    public static void leaveAnvilName(AnvilScreen screen, boolean forward) {
        screen.setFocused(null);
        moveFromVirtualBlock(screen, ANVIL_NAME_BLOCK, forward);
    }

    private static void enterBlock(AbstractContainerScreen<?> screen, AccessorAbstractContainerScreen acc,
                                   AbstractContainerMenu menu, NavBlock target, boolean forward) {
        currentBlockId = target.id();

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

        if (target.slots().isEmpty()) return;
        Slot targetSlot = target.slots().get(0);
        Integer savedMenuIdx = lastSlotByBlock.get(target.id());
        if (savedMenuIdx != null && savedMenuIdx >= 0 && savedMenuIdx < menu.slots.size()) {
            Slot savedSlot = menu.slots.get(savedMenuIdx);
            if (target.slots().contains(savedSlot)) {
                targetSlot = savedSlot;
            }
        }

        int menuIdx = menu.slots.indexOf(targetSlot);
        if (menuIdx >= 0) {
            selectedIndex = menuIdx;
            lastSlotByBlock.put(target.id(), menuIdx);
        }

        acc.mcaccess$setHoveredSlot(targetSlot);
        lastAnnouncedSlotRef = new WeakReference<>(targetSlot);
        SpeechEngine.getInstance().speak(target.label(), true);
        announceSlot(screen, targetSlot, false);
    }

    private static List<NavBlock> getBlocks(AbstractContainerScreen<?> screen, AbstractContainerMenu menu) {
        List<NavBlock> blocks = new ArrayList<>();
        Comparator<Slot> byPos = Comparator.comparingInt((Slot s) -> s.y).thenComparingInt(s -> s.x);

        if (screen instanceof InventoryScreen || menu instanceof InventoryMenu) {
            List<Slot> inventorySlots = new ArrayList<>();
            List<Slot> craftingSlots = new ArrayList<>();
            List<Slot> armorOffhandSlots = new ArrayList<>();

            for (Slot slot : menu.slots) {
                if (slot.container instanceof Inventory) {
                    int cSlot = slot.getContainerSlot();
                    if (cSlot >= 36) {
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
            if (!armorOffhandSlots.isEmpty()) {
                blocks.add(new NavBlock("armor_offhand", tr("mcaccessibility.block.armor_offhand"), BlockType.SLOTS, armorOffhandSlots));
            }
        } else {
            List<Slot> containerSlots = new ArrayList<>();
            List<Slot> inventorySlots = new ArrayList<>();

            for (Slot slot : menu.slots) {
                if (slot.container instanceof Inventory) {
                    inventorySlots.add(slot);
                } else {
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
                blocks.add(new NavBlock("inventory", tr("mcaccessibility.block.inventory"), BlockType.SLOTS, inventorySlots));
            }
        }

        if (screen instanceof AbstractRecipeBookScreen<?>) {
            blocks.add(new NavBlock("recipe_book", tr("mcaccessibility.recipe_book.opened"), BlockType.RECIPE_BOOK, List.of()));
        }

        return blocks;
    }

    private static NavBlock findBlockById(List<NavBlock> blocks, String id) {
        if (id == null) return null;
        for (NavBlock block : blocks) {
            if (block.id().equals(id)) return block;
        }
        return null;
    }

    private static NavBlock findBlockForSlot(List<NavBlock> blocks, Slot slot) {
        for (NavBlock block : blocks) {
            if (block.type() == BlockType.SLOTS && block.slots().contains(slot)) {
                return block;
            }
        }
        return null;
    }

    private static Slot findSpatialNeighbor(List<Slot> blockSlots, Slot current, int dirX, int dirY, boolean irregularLayout) {
        if (blockSlots.size() <= 1) return current;

        int cx = current.x;
        int cy = current.y;
        final int ROW_TOLERANCE = 12;
        final int COL_TOLERANCE = 10;

        if (dirX != 0) {
            Slot best = null;
            int bestDx = Integer.MAX_VALUE;
            int bestDy = Integer.MAX_VALUE;

            for (Slot s : blockSlots) {
                if (s == current) continue;
                int dy = Math.abs(s.y - cy);
                if (dy > ROW_TOLERANCE) continue;
                int dx = (s.x - cx) * dirX;
                if (dx > 0) {
                    if (dx < bestDx || (dx == bestDx && dy < bestDy)) {
                        best = s;
                        bestDx = dx;
                        bestDy = dy;
                    }
                }
            }
            if (best != null) return best;
            if (irregularLayout) {
                Slot diagonal = findDirectionalNeighbor(blockSlots, current, dirX, dirY);
                if (diagonal != null) return diagonal;
            }

            // Wrap around within the same row
            Slot wrap = null;
            int extremeX = dirX > 0 ? Integer.MAX_VALUE : Integer.MIN_VALUE;
            int wrapDy = Integer.MAX_VALUE;
            for (Slot s : blockSlots) {
                int dy = Math.abs(s.y - cy);
                if (dy > ROW_TOLERANCE) continue;
                if ((dirX > 0 && s.x < extremeX) || (dirX < 0 && s.x > extremeX)
                        || (s.x == extremeX && dy < wrapDy)) {
                    wrap = s;
                    extremeX = s.x;
                    wrapDy = dy;
                }
            }
            if (wrap != null && wrap != current) return wrap;

            // Fallback: linear step within block
            int idx = blockSlots.indexOf(current);
            if (idx >= 0) {
                int nextIdx = dirX > 0 ? (idx + 1) % blockSlots.size() : (idx - 1 + blockSlots.size()) % blockSlots.size();
                return blockSlots.get(nextIdx);
            }
        }

        if (dirY != 0) {
            Slot best = null;
            int bestDy = Integer.MAX_VALUE;
            int bestDx = Integer.MAX_VALUE;

            for (Slot s : blockSlots) {
                if (s == current) continue;
                int dx = Math.abs(s.x - cx);
                if (dx > COL_TOLERANCE) continue;
                int dy = (s.y - cy) * dirY;
                if (dy > 0) {
                    if (dy < bestDy || (dy == bestDy && dx < bestDx)) {
                        best = s;
                        bestDy = dy;
                        bestDx = dx;
                    }
                }
            }
            if (best != null) return best;
            if (irregularLayout) {
                Slot diagonal = findDirectionalNeighbor(blockSlots, current, dirX, dirY);
                if (diagonal != null) return diagonal;
            }

            // Wrap around within the same column
            Slot wrap = null;
            int extremeY = dirY > 0 ? Integer.MAX_VALUE : Integer.MIN_VALUE;
            int wrapDx = Integer.MAX_VALUE;
            for (Slot s : blockSlots) {
                int dx = Math.abs(s.x - cx);
                if (dx > COL_TOLERANCE) continue;
                if ((dirY > 0 && s.y < extremeY) || (dirY < 0 && s.y > extremeY)
                        || (s.y == extremeY && dx < wrapDx)) {
                    wrap = s;
                    extremeY = s.y;
                    wrapDx = dx;
                }
            }
            if (wrap != null && wrap != current) return wrap;
        }

        return current;
    }

    private static Slot findDirectionalNeighbor(List<Slot> slots, Slot current, int dirX, int dirY) {
        Slot best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Slot slot : slots) {
            int dx = slot.x - current.x;
            int dy = slot.y - current.y;
            if (dx * dirX + dy * dirY <= 0) continue;
            int distance = dx * dx + dy * dy;
            if (distance < bestDistance) {
                best = slot;
                bestDistance = distance;
            }
        }
        return best;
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
        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();
        if (menu == null || menu.slots.isEmpty()) return;

        if (selectedIndex >= 0 && selectedIndex < menu.slots.size()) {
            Slot slot = menu.slots.get(selectedIndex);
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
        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();
        if (menu != null && selectedIndex >= 0 && selectedIndex < menu.slots.size()) {
            announceSlot(screen, menu.slots.get(selectedIndex), true);
        }
    }

    public static void repeatCurrentNoInterrupt(AbstractContainerScreen<?> screen) {
        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();
        if (menu != null && selectedIndex >= 0 && selectedIndex < menu.slots.size()) {
            announceSlot(screen, menu.slots.get(selectedIndex), false);
        }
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
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled() || !config.isInventoryNarrationEnabled()) return;
        if (slot == null) return;

        AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
        AbstractContainerMenu menu = acc.mcaccess$getMenu();

        StringBuilder sb = new StringBuilder();
        String label = WorkstationSlots.label(menu, slot);
        sb.append(label.isEmpty() ? I18n.get("mcaccessibility.inventory.slot", slot.getContainerSlot() + 1) : label)
                .append(". ");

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
                            String line = tooltip.get(i).getString().trim();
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
}
