package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.mixin.AccessorAbstractContainerScreen;
import com.github.lostcra.mcaccessibility.mixin.AccessorAbstractRecipeBookScreen;
import com.github.lostcra.mcaccessibility.mixin.AccessorOverlayRecipeButton;
import com.github.lostcra.mcaccessibility.mixin.AccessorOverlayRecipeComponent;
import com.github.lostcra.mcaccessibility.mixin.AccessorRecipeBookComponent;
import com.github.lostcra.mcaccessibility.mixin.AccessorRecipeBookPage;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.gui.screens.recipebook.SearchRecipeBookCategory;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.ExtendedRecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

public final class RecipeBookNavigator {
    public enum Zone {
        RECIPES,
        TABS,
        SEARCH,
        FILTER,
        PAGES,
        OVERLAY
    }

    private static boolean active = false;
    private static Zone zone = Zone.RECIPES;
    private static int recipeIndex = 0;
    private static int tabIndex = 0;
    private static int pageButtonIndex = 1; // 0 = back, 1 = forward
    private static int overlayIndex = 0;

    private static WeakReference<Object> lastHoveredRef = new WeakReference<>(null);
    private static boolean lastKnownVisible = false;

    private RecipeBookNavigator() {}

    public static void reset() {
        active = false;
        zone = Zone.RECIPES;
        recipeIndex = 0;
        tabIndex = 0;
        pageButtonIndex = 1;
        overlayIndex = 0;
        lastHoveredRef = new WeakReference<>(null);
        lastKnownVisible = false;
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean isSearchFocused(AbstractRecipeBookScreen<?> screen) {
        if (!active || zone != Zone.SEARCH) return false;
        RecipeBookComponent<?> comp = getComponent(screen);
        if (comp == null || !comp.isVisible()) return false;
        EditBox searchBox = ((AccessorRecipeBookComponent) comp).mcaccess$getSearchBox();
        return searchBox != null && searchBox.isFocused();
    }

    public static void toggleFocus(AbstractRecipeBookScreen<?> screen) {
        if (active) {
            exitRecipeBook(screen);
        } else {
            enterRecipeBook(screen);
        }
    }

    public static void enterRecipeBook(AbstractRecipeBookScreen<?> screen) {
        enterRecipeBook(screen, true);
    }

    public static void enterRecipeBook(AbstractRecipeBookScreen<?> screen, boolean fromStart) {
        RecipeBookComponent<?> comp = getComponent(screen);
        if (comp == null) return;

        if (!comp.isVisible()) {
            comp.toggleVisibility();
            AccessorAbstractContainerScreen acc = (AccessorAbstractContainerScreen) screen;
            acc.mcaccess$setLeftPos(comp.updateScreenPosition(screen.width, acc.mcaccess$getImageWidth()));
            ((AccessorAbstractRecipeBookScreen) screen).mcaccess$onRecipeBookButtonClick();
            lastKnownVisible = true;
        }

        active = true;
        List<Zone> order = getZoneOrder(comp);
        zone = fromStart ? Zone.RECIPES : order.get(order.size() - 1);
        recipeIndex = 0;
        syncTabIndex(comp);

        EditBox searchBox = ((AccessorRecipeBookComponent) comp).mcaccess$getSearchBox();
        if (searchBox != null) {
            searchBox.setFocused(zone == Zone.SEARCH);
        }

        StringBuilder sb = new StringBuilder();
        sb.append(tr("mcaccessibility.recipe_book.opened")).append(". ");
        if (zone == Zone.RECIPES) {
            sb.append(getCurrentTabAnnouncement(comp)).append(". ");
            sb.append(getCurrentRecipeAnnouncement(screen, comp));
            SpeechEngine.getInstance().speak(sb.toString(), true);
        } else {
            SpeechEngine.getInstance().speak(sb.toString(), true);
            announceCurrentZone(screen, comp, false);
        }
    }

    public static void exitRecipeBook(AbstractRecipeBookScreen<?> screen) {
        deactivateRecipeBook(screen);
        SpeechEngine.getInstance().speak(tr("mcaccessibility.recipe_book.returned_to_inventory"), true);
        InventoryNavigator.repeatCurrentNoInterrupt(screen);
    }

    private static void deactivateRecipeBook(AbstractRecipeBookScreen<?> screen) {
        active = false;
        RecipeBookComponent<?> comp = getComponent(screen);
        if (comp != null) {
            EditBox searchBox = ((AccessorRecipeBookComponent) comp).mcaccess$getSearchBox();
            if (searchBox != null) {
                searchBox.setFocused(false);
            }
            RecipeBookPage page = ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
            if (page != null) {
                OverlayRecipeComponent overlay = ((AccessorRecipeBookPage) page).mcaccess$getOverlay();
                if (overlay != null && overlay.isVisible()) {
                    overlay.setVisible(false);
                }
            }
        }
    }

    public static void onTick(AbstractRecipeBookScreen<?> screen) {
        RecipeBookComponent<?> comp = getComponent(screen);
        if (comp == null) return;

        boolean visible = comp.isVisible();
        if (visible != lastKnownVisible) {
            lastKnownVisible = visible;
            if (!visible && active) {
                active = false;
            }
        }

        if (!visible || !AccessibilityConfig.get().isInventoryNarrationEnabled()) {
            return;
        }

        AccessorRecipeBookComponent accComp = (AccessorRecipeBookComponent) comp;
        RecipeBookPage page = accComp.mcaccess$getRecipeBookPage();
        if (page == null) return;
        AccessorRecipeBookPage accPage = (AccessorRecipeBookPage) page;

        // Check overlay hover
        OverlayRecipeComponent overlay = accPage.mcaccess$getOverlay();
        if (overlay != null && overlay.isVisible()) {
            List<AbstractWidget> overlayBtns = ((AccessorOverlayRecipeComponent) overlay).mcaccess$getRecipeButtons();
            for (AbstractWidget btn : overlayBtns) {
                if (btn.visible && btn.isHovered()) {
                    if (lastHoveredRef.get() != btn) {
                        lastHoveredRef = new WeakReference<>(btn);
                        announceOverlayButton(screen, overlay, btn, overlayBtns.indexOf(btn), overlayBtns.size(), true);
                    }
                    return;
                }
            }
        }

        // Check recipe button hover
        RecipeButton hovered = accPage.mcaccess$getHoveredButton();
        if (hovered != null && hovered.visible) {
            if (lastHoveredRef.get() != hovered) {
                lastHoveredRef = new WeakReference<>(hovered);
                SpeechEngine.getInstance().speak(buildRecipeButtonText(screen, comp, hovered), true);
            }
            return;
        }

        // Check tab buttons hover
        for (RecipeBookTabButton tab : accComp.mcaccess$getTabButtons()) {
            if (tab.visible && tab.isHovered()) {
                if (lastHoveredRef.get() != tab) {
                    lastHoveredRef = new WeakReference<>(tab);
                    List<RecipeBookTabButton> visibleTabs = getVisibleTabs(comp);
                    int idx = visibleTabs.indexOf(tab) + 1;
                    SpeechEngine.getInstance().speak(
                            tr("mcaccessibility.recipe_book.tab_item", idx, visibleTabs.size(), getCategoryName(tab.getCategory())),
                            true
                    );
                }
                return;
            }
        }

        // Check filter button hover
        CycleButton<Boolean> filterBtn = accComp.mcaccess$getFilterButton();
        if (filterBtn != null && filterBtn.visible && filterBtn.isHovered()) {
            if (lastHoveredRef.get() != filterBtn) {
                lastHoveredRef = new WeakReference<>(filterBtn);
                SpeechEngine.getInstance().speak(getFilterAnnouncement(comp), true);
            }
            return;
        }

        // Check page buttons hover
        ImageButton backBtn = accPage.mcaccess$getBackButton();
        if (backBtn != null && backBtn.visible && backBtn.isHovered()) {
            if (lastHoveredRef.get() != backBtn) {
                lastHoveredRef = new WeakReference<>(backBtn);
                SpeechEngine.getInstance().speak(tr("mcaccessibility.recipe_book.prev_page"), true);
            }
            return;
        }
        ImageButton fwdBtn = accPage.mcaccess$getForwardButton();
        if (fwdBtn != null && fwdBtn.visible && fwdBtn.isHovered()) {
            if (lastHoveredRef.get() != fwdBtn) {
                lastHoveredRef = new WeakReference<>(fwdBtn);
                SpeechEngine.getInstance().speak(tr("mcaccessibility.recipe_book.next_page"), true);
            }
        }
    }

    public static boolean handleKeyPressed(AbstractRecipeBookScreen<?> screen, KeyEvent event) {
        RecipeBookComponent<?> comp = getComponent(screen);
        if (comp == null || !comp.isVisible()) {
            active = false;
            return false;
        }

        AccessorRecipeBookComponent accComp = (AccessorRecipeBookComponent) comp;
        RecipeBookPage page = accComp.mcaccess$getRecipeBookPage();
        AccessorRecipeBookPage accPage = page != null ? (AccessorRecipeBookPage) page : null;
        OverlayRecipeComponent overlay = accPage != null ? accPage.mcaccess$getOverlay() : null;

        // If overlay is visible, keep zone in OVERLAY
        if (overlay != null && overlay.isVisible()) {
            return handleOverlayKeyPressed(screen, comp, overlay, event);
        } else if (zone == Zone.OVERLAY) {
            zone = Zone.RECIPES;
        }

        int key = event.key();

        // Search box special handling
        if (zone == Zone.SEARCH) {
            EditBox searchBox = accComp.mcaccess$getSearchBox();
            if (event.isCycleFocus() || key == InputConstants.KEY_TAB) {
                if (searchBox != null) searchBox.setFocused(false);
                moveZone(screen, comp, !event.hasShiftDown());
                return true;
            }
            if (event.isDown() || key == InputConstants.KEY_DOWN
                    || event.isConfirmation() || key == InputConstants.KEY_RETURN) {
                if (searchBox != null) searchBox.setFocused(false);
                zone = Zone.RECIPES;
                recipeIndex = 0;
                SpeechEngine.getInstance().speak(getCurrentRecipeAnnouncement(screen, comp), true);
                return true;
            }
            if (key == InputConstants.KEY_ESCAPE) {
                if (searchBox != null) searchBox.setFocused(false);
                exitRecipeBook(screen);
                return true;
            }
            // Let EditBox handle typing, backspace, arrows inside text
            return false;
        }

        // Tab / Shift+Tab cycles through zones and exits to adjacent inventory blocks at boundaries
        if (event.isCycleFocus() || key == InputConstants.KEY_TAB) {
            moveZone(screen, comp, !event.hasShiftDown());
            return true;
        }

        // PageUp / PageDown works from anywhere in Recipe Book
        if (key == InputConstants.KEY_PAGEUP) {
            turnPage(screen, comp, -1, false);
            return true;
        }
        if (key == InputConstants.KEY_PAGEDOWN) {
            turnPage(screen, comp, 1, false);
            return true;
        }

        // Repeat current element
        if (key == InputConstants.KEY_R || event.keycode() == InputConstants.KEYCODE_R) {
            announceCurrentZone(screen, comp);
            return true;
        }

        switch (zone) {
            case RECIPES -> {
                return handleRecipesKeyPressed(screen, comp, event);
            }
            case TABS -> {
                return handleTabsKeyPressed(screen, comp, event);
            }
            case FILTER -> {
                if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
                    accComp.mcaccess$toggleFiltering();
                    SpeechEngine.getInstance().speak(getFilterAnnouncement(comp), true);
                    return true;
                }
                if (event.isLeft() || key == InputConstants.KEY_LEFT || event.isUp() || key == InputConstants.KEY_UP) {
                    moveZone(screen, comp, false);
                    return true;
                }
                if (event.isRight() || key == InputConstants.KEY_RIGHT || event.isDown() || key == InputConstants.KEY_DOWN) {
                    moveZone(screen, comp, true);
                    return true;
                }
            }
            case PAGES -> {
                return handlePagesKeyPressed(screen, comp, event);
            }
            default -> {}
        }

        return false;
    }

    private static boolean handleOverlayKeyPressed(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp,
                                                 OverlayRecipeComponent overlay, KeyEvent event) {
        int key = event.key();
        List<AbstractWidget> buttons = ((AccessorOverlayRecipeComponent) overlay).mcaccess$getRecipeButtons();
        if (buttons.isEmpty()) {
            overlay.setVisible(false);
            zone = Zone.RECIPES;
            return true;
        }

        if (key == InputConstants.KEY_ESCAPE) {
            overlay.setVisible(false);
            zone = Zone.RECIPES;
            SpeechEngine.getInstance().speak(tr("mcaccessibility.recipe_book.overlay_closed") + ". " + getCurrentRecipeAnnouncement(screen, comp), true);
            return true;
        }

        if ((event.isCycleFocus() || key == InputConstants.KEY_TAB) && event.hasShiftDown()) {
            exitRecipeBook(screen);
            return true;
        }

        int cols = buttons.size() <= 16 ? 4 : 5;
        int total = buttons.size();

        if (event.isLeft() || key == InputConstants.KEY_LEFT) {
            overlayIndex = (overlayIndex - 1 + total) % total;
            announceOverlayButton(screen, overlay, buttons.get(overlayIndex), overlayIndex, total, true);
            return true;
        }
        if (event.isRight() || key == InputConstants.KEY_RIGHT || event.isCycleFocus() || key == InputConstants.KEY_TAB) {
            overlayIndex = (overlayIndex + 1) % total;
            announceOverlayButton(screen, overlay, buttons.get(overlayIndex), overlayIndex, total, true);
            return true;
        }
        if (event.isUp() || key == InputConstants.KEY_UP) {
            overlayIndex = (overlayIndex - cols + total) % total;
            announceOverlayButton(screen, overlay, buttons.get(overlayIndex), overlayIndex, total, true);
            return true;
        }
        if (event.isDown() || key == InputConstants.KEY_DOWN) {
            overlayIndex = (overlayIndex + cols) % total;
            announceOverlayButton(screen, overlay, buttons.get(overlayIndex), overlayIndex, total, true);
            return true;
        }
        if (key == InputConstants.KEY_R || event.keycode() == InputConstants.KEYCODE_R) {
            announceOverlayButton(screen, overlay, buttons.get(overlayIndex), overlayIndex, total, true);
            return true;
        }
        if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            if (overlayIndex >= 0 && overlayIndex < total) {
                AbstractWidget btn = buttons.get(overlayIndex);
                AccessorOverlayRecipeButton accBtn = (AccessorOverlayRecipeButton) btn;
                RecipeDisplayId recipeId = accBtn.mcaccess$getRecipe();
                RecipeCollection collection = overlay.getRecipeCollection();
                if (collection == null || recipeId == null) return true;
                overlay.setVisible(false);
                zone = Zone.RECIPES;
                selectRecipe(comp, collection, recipeId, event.hasShiftDown(),
                        tr("mcaccessibility.recipe_book.variant_label", overlayIndex + 1));
            }
            return true;
        }

        return false;
    }

    private static boolean handleRecipesKeyPressed(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp, KeyEvent event) {
        AccessorRecipeBookPage accPage = (AccessorRecipeBookPage) ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
        List<RecipeButton> visibleBtns = getVisibleRecipeButtons(accPage);
        int key = event.key();

        if (visibleBtns.isEmpty()) {
            if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
                SpeechEngine.getInstance().speak(tr("mcaccessibility.recipe_book.empty_page"), true);
                return true;
            }
            return false;
        }

        recipeIndex = Math.max(0, Math.min(recipeIndex, visibleBtns.size() - 1));

        if (event.isLeft() || key == InputConstants.KEY_LEFT) {
            if (recipeIndex > 0) {
                recipeIndex--;
                SpeechEngine.getInstance().speak(buildRecipeButtonText(screen, comp, visibleBtns.get(recipeIndex)), true);
            } else if (accPage.mcaccess$getTotalPages() > 1) {
                turnPage(screen, comp, -1, true);
            } else {
                recipeIndex = visibleBtns.size() - 1;
                SpeechEngine.getInstance().speak(buildRecipeButtonText(screen, comp, visibleBtns.get(recipeIndex)), true);
            }
            return true;
        }

        if (event.isRight() || key == InputConstants.KEY_RIGHT) {
            if (recipeIndex < visibleBtns.size() - 1) {
                recipeIndex++;
                SpeechEngine.getInstance().speak(buildRecipeButtonText(screen, comp, visibleBtns.get(recipeIndex)), true);
            } else if (accPage.mcaccess$getTotalPages() > 1) {
                turnPage(screen, comp, 1, false);
            } else {
                recipeIndex = 0;
                SpeechEngine.getInstance().speak(buildRecipeButtonText(screen, comp, visibleBtns.get(recipeIndex)), true);
            }
            return true;
        }

        if (event.isUp() || key == InputConstants.KEY_UP) {
            if (recipeIndex - 5 >= 0) {
                recipeIndex -= 5;
            } else {
                int col = recipeIndex % 5;
                int lastRowIdx = ((visibleBtns.size() - 1) / 5) * 5 + col;
                if (lastRowIdx >= visibleBtns.size()) {
                    lastRowIdx -= 5;
                }
                recipeIndex = Math.max(0, lastRowIdx);
            }
            SpeechEngine.getInstance().speak(buildRecipeButtonText(screen, comp, visibleBtns.get(recipeIndex)), true);
            return true;
        }

        if (event.isDown() || key == InputConstants.KEY_DOWN) {
            if (recipeIndex + 5 < visibleBtns.size()) {
                recipeIndex += 5;
            } else {
                recipeIndex = recipeIndex % 5;
                if (recipeIndex >= visibleBtns.size()) {
                    recipeIndex = visibleBtns.size() - 1;
                }
            }
            SpeechEngine.getInstance().speak(buildRecipeButtonText(screen, comp, visibleBtns.get(recipeIndex)), true);
            return true;
        }

        // Open variants overlay (V or O)
        if (key == InputConstants.KEY_V || key == InputConstants.KEY_O) {
            RecipeButton btn = visibleBtns.get(recipeIndex);
            if (!btn.isOnlyOption()) {
                openOverlayForButton(screen, comp, accPage, btn);
            } else {
                SpeechEngine.getInstance().speak(tr("mcaccessibility.recipe_book.single_variant"), true);
            }
            return true;
        }

        if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            RecipeButton btn = visibleBtns.get(recipeIndex);
            RecipeCollection collection = btn.getCollection();
            RecipeDisplayId recipeId = btn.getCurrentRecipe();
            if (collection != null && recipeId != null) {
                ItemStack stack = btn.getDisplayStack();
                String itemName = stack.isEmpty() ? "" : stack.getHoverName().getString();
                selectRecipe(comp, collection, recipeId, event.hasShiftDown(), itemName);
            }
            return true;
        }

        return false;
    }

    private static void selectRecipe(RecipeBookComponent<?> comp, RecipeCollection collection,
                                     RecipeDisplayId recipeId, boolean craftAll, String label) {
        boolean craftable = collection.isCraftable(recipeId);
        boolean requested = ((AccessorRecipeBookComponent) comp).mcaccess$tryPlaceRecipe(collection, recipeId, craftAll);
        String key = craftable ? "mcaccessibility.recipe_book.selected"
                : requested ? "mcaccessibility.recipe_book.template_requested" : "mcaccessibility.recipe_book.missing_ingredients";
        SpeechEngine.getInstance().speak(tr(key, label), true);
    }

    private static boolean handleTabsKeyPressed(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp, KeyEvent event) {
        List<RecipeBookTabButton> tabs = getVisibleTabs(comp);
        if (tabs.isEmpty()) return false;

        int key = event.key();
        if (event.isUp() || key == InputConstants.KEY_UP || event.isLeft() || key == InputConstants.KEY_LEFT) {
            tabIndex = (tabIndex - 1 + tabs.size()) % tabs.size();
            selectTab(screen, comp, tabs.get(tabIndex), tabIndex, tabs.size());
            return true;
        }
        if (event.isDown() || key == InputConstants.KEY_DOWN || event.isRight() || key == InputConstants.KEY_RIGHT) {
            tabIndex = (tabIndex + 1) % tabs.size();
            selectTab(screen, comp, tabs.get(tabIndex), tabIndex, tabs.size());
            return true;
        }
        if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            zone = Zone.RECIPES;
            recipeIndex = 0;
            SpeechEngine.getInstance().speak(getCurrentRecipeAnnouncement(screen, comp), true);
            return true;
        }
        return false;
    }

    private static boolean handlePagesKeyPressed(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp, KeyEvent event) {
        AccessorRecipeBookPage accPage = (AccessorRecipeBookPage) ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
        int key = event.key();

        if (event.isLeft() || key == InputConstants.KEY_LEFT || event.isRight() || key == InputConstants.KEY_RIGHT) {
            pageButtonIndex = (pageButtonIndex == 0) ? 1 : 0;
            String label = pageButtonIndex == 0
                    ? tr("mcaccessibility.recipe_book.prev_page")
                    : tr("mcaccessibility.recipe_book.next_page");
            SpeechEngine.getInstance().speak(label + ". " + getPageStatusText(accPage), true);
            return true;
        }

        if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            turnPage(screen, comp, pageButtonIndex == 0 ? -1 : 1, false);
            return true;
        }
        return false;
    }

    private static void selectTab(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp,
                                  RecipeBookTabButton tab, int idx, int total) {
        ((AccessorRecipeBookComponent) comp).mcaccess$onTabButtonPress(tab);
        recipeIndex = 0;
        String tabMsg = tr("mcaccessibility.recipe_book.tab_item", idx + 1, total, getCategoryName(tab.getCategory()));
        AccessorRecipeBookPage accPage = (AccessorRecipeBookPage) ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
        int visibleCount = getVisibleRecipeButtons(accPage).size();
        String countMsg = visibleCount > 0
                ? tr("mcaccessibility.recipe_book.recipes_count", visibleCount)
                : tr("mcaccessibility.recipe_book.empty_page");
        SpeechEngine.getInstance().speak(tabMsg + ". " + countMsg, true);
    }

    private static void turnPage(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp, int delta, boolean selectLast) {
        AccessorRecipeBookPage accPage = (AccessorRecipeBookPage) ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
        int totalPages = accPage.mcaccess$getTotalPages();
        if (totalPages <= 1) {
            SpeechEngine.getInstance().speak(tr("mcaccessibility.recipe_book.single_page"), true);
            return;
        }

        int current = accPage.mcaccess$getCurrentPage();
        int next = (current + delta + totalPages) % totalPages;
        accPage.mcaccess$setCurrentPage(next);
        accPage.mcaccess$updateButtonsForPage();

        List<RecipeButton> visibleBtns = getVisibleRecipeButtons(accPage);
        if (visibleBtns.isEmpty()) {
            recipeIndex = 0;
            SpeechEngine.getInstance().speak(getPageStatusText(accPage) + ". " + tr("mcaccessibility.recipe_book.empty_page"), true);
        } else {
            recipeIndex = selectLast ? visibleBtns.size() - 1 : 0;
            String pageText = getPageStatusText(accPage);
            if (zone == Zone.RECIPES) {
                SpeechEngine.getInstance().speak(pageText + ". " + buildRecipeButtonText(screen, comp, visibleBtns.get(recipeIndex)), true);
            } else {
                SpeechEngine.getInstance().speak(pageText, true);
            }
        }
    }

    private static void openOverlayForButton(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp,
                                             AccessorRecipeBookPage accPage, RecipeButton btn) {
        AccessorRecipeBookComponent accComp = (AccessorRecipeBookComponent) comp;
        Minecraft mc = accComp.mcaccess$getMinecraft();
        if (mc == null || mc.level == null) return;

        ContextMap context = SlotDisplayContext.fromLevel(mc.level);
        OverlayRecipeComponent overlay = accPage.mcaccess$getOverlay();
        overlay.init(
                btn.getCollection(),
                context,
                accComp.mcaccess$isFiltering(),
                btn.getX(),
                btn.getY(),
                accComp.mcaccess$getXOrigin() + 86,
                accComp.mcaccess$getYOrigin() + 16,
                btn.getWidth()
        );
        overlay.setVisible(true);
        zone = Zone.OVERLAY;
        overlayIndex = 0;

        List<AbstractWidget> buttons = ((AccessorOverlayRecipeComponent) overlay).mcaccess$getRecipeButtons();
        if (!buttons.isEmpty()) {
            announceOverlayButton(screen, overlay, buttons.get(0), 0, buttons.size(), true);
        }
    }

    private static List<Zone> getZoneOrder(RecipeBookComponent<?> comp) {
        AccessorRecipeBookPage accPage = (AccessorRecipeBookPage) ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
        boolean hasPages = accPage != null && accPage.mcaccess$getTotalPages() > 1;

        List<Zone> order = new ArrayList<>();
        order.add(Zone.RECIPES);
        order.add(Zone.TABS);
        order.add(Zone.SEARCH);
        order.add(Zone.FILTER);
        if (hasPages) {
            order.add(Zone.PAGES);
        }
        return order;
    }

    private static void moveZone(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp, boolean forward) {
        List<Zone> order = getZoneOrder(comp);

        int idx = order.indexOf(zone);
        if (idx < 0) idx = 0;

        if (forward && idx >= order.size() - 1) {
            deactivateRecipeBook(screen);
            InventoryNavigator.moveFromVirtualBlock(screen, "recipe_book", true);
            return;
        }
        if (!forward && idx <= 0) {
            deactivateRecipeBook(screen);
            InventoryNavigator.moveFromVirtualBlock(screen, "recipe_book", false);
            return;
        }

        idx = forward ? idx + 1 : idx - 1;
        zone = order.get(idx);

        EditBox searchBox = ((AccessorRecipeBookComponent) comp).mcaccess$getSearchBox();
        if (searchBox != null) {
            searchBox.setFocused(zone == Zone.SEARCH);
        }

        announceCurrentZone(screen, comp, true);
    }

    private static void announceCurrentZone(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp) {
        announceCurrentZone(screen, comp, true);
    }

    private static void announceCurrentZone(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp, boolean interrupt) {
        switch (zone) {
            case RECIPES -> SpeechEngine.getInstance().speak(getCurrentRecipeAnnouncement(screen, comp), interrupt);
            case TABS -> {
                syncTabIndex(comp);
                SpeechEngine.getInstance().speak(getCurrentTabAnnouncement(comp), interrupt);
            }
            case SEARCH -> {
                EditBox searchBox = ((AccessorRecipeBookComponent) comp).mcaccess$getSearchBox();
                String text = searchBox != null ? searchBox.getValue().trim() : "";
                String msg = text.isEmpty()
                        ? tr("mcaccessibility.recipe_book.search_empty")
                        : tr("mcaccessibility.recipe_book.search_value", text);
                SpeechEngine.getInstance().speak(msg, interrupt);
            }
            case FILTER -> SpeechEngine.getInstance().speak(getFilterAnnouncement(comp), interrupt);
            case PAGES -> {
                AccessorRecipeBookPage accPage = (AccessorRecipeBookPage) ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
                String btnLabel = pageButtonIndex == 0
                        ? tr("mcaccessibility.recipe_book.prev_page")
                        : tr("mcaccessibility.recipe_book.next_page");
                SpeechEngine.getInstance().speak(btnLabel + ". " + getPageStatusText(accPage), interrupt);
            }
            case OVERLAY -> {
                AccessorRecipeBookPage accPage = (AccessorRecipeBookPage) ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
                OverlayRecipeComponent overlay = accPage.mcaccess$getOverlay();
                List<AbstractWidget> buttons = ((AccessorOverlayRecipeComponent) overlay).mcaccess$getRecipeButtons();
                if (!buttons.isEmpty()) {
                    overlayIndex = Math.max(0, Math.min(overlayIndex, buttons.size() - 1));
                    announceOverlayButton(screen, overlay, buttons.get(overlayIndex), overlayIndex, buttons.size(), interrupt);
                }
            }
        }
    }

    private static void announceOverlayButton(AbstractRecipeBookScreen<?> screen, OverlayRecipeComponent overlay,
                                              AbstractWidget btn, int idx, int total, boolean interrupt) {
        AccessorOverlayRecipeButton accBtn = (AccessorOverlayRecipeButton) btn;
        RecipeDisplayId recipeId = accBtn.mcaccess$getRecipe();
        RecipeCollection collection = overlay.getRecipeCollection();
        boolean craftable = collection != null && recipeId != null && collection.isCraftable(recipeId);

        RecipeDisplayEntry entry = findRecipe(collection, recipeId);
        ContextMap context = getDisplayContext(getComponent(screen));
        ItemStack result = entry != null && context != null
                ? entry.resultItems(context).stream().findFirst().orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        String ingredients = context != null && AccessibilityConfig.get().isDetailedTooltips()
                ? CraftingNarration.ingredients(entry, context) : "";
        SpeechEngine.getInstance().speak(CraftingNarration.describe(
                tr("mcaccessibility.recipe_book.variant_item", idx + 1, total),
                CraftingNarration.resultName(result), CraftingNarration.availability(craftable), ingredients), interrupt);
    }

    private static String getCurrentRecipeAnnouncement(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp) {
        AccessorRecipeBookPage accPage = (AccessorRecipeBookPage) ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
        List<RecipeButton> visibleBtns = getVisibleRecipeButtons(accPage);
        if (visibleBtns.isEmpty()) {
            return tr("mcaccessibility.recipe_book.empty_page");
        }
        recipeIndex = Math.max(0, Math.min(recipeIndex, visibleBtns.size() - 1));
        return buildRecipeButtonText(screen, comp, visibleBtns.get(recipeIndex));
    }

    private static String buildRecipeButtonText(AbstractRecipeBookScreen<?> screen, RecipeBookComponent<?> comp, RecipeButton btn) {
        ItemStack stack = btn.getDisplayStack();
        if (stack.isEmpty()) {
            return tr("mcaccessibility.recipe_book.empty_slot");
        }

        RecipeCollection collection = btn.getCollection();
        RecipeDisplayId recipeId = btn.getCurrentRecipe();
        var page = (AccessorRecipeBookPage) ((AccessorRecipeBookComponent) comp).mcaccess$getRecipeBookPage();
        List<RecipeButton> buttons = getVisibleRecipeButtons(page);
        int index = buttons.indexOf(btn);
        boolean detailed = AccessibilityConfig.get().isDetailedTooltips();
        ContextMap context = detailed ? getDisplayContext(comp) : null;
        String ingredients = context != null ? CraftingNarration.ingredients(findRecipe(collection, recipeId), context) : "";
        StringBuilder sb = new StringBuilder(CraftingNarration.describe(
                index >= 0 ? CraftingNarration.tr("position", index + 1, buttons.size()) : "",
                CraftingNarration.resultName(stack),
                collection != null && recipeId != null ? CraftingNarration.availability(collection.isCraftable(recipeId)) : "",
                ingredients));

        if (!btn.isOnlyOption()) {
            sb.append(". ").append(tr("mcaccessibility.recipe_book.multiple_variants"));
        }

        if (detailed) {
            // Add item tooltip details (enchantments, stats, etc.)
            try {
                List<Component> tooltip = btn.getTooltipText(stack);
                if (tooltip != null && tooltip.size() > 1) {
                    String itemTitle = stack.getHoverName().getString().trim();
                    for (int i = 1; i < tooltip.size(); i++) {
                        String line = EnchantmentNarration.tooltipLine(stack, tooltip.get(i));
                        if (!line.isEmpty() && !line.equals(itemTitle)) {
                            sb.append(". ").append(line);
                        }
                    }
                }
            } catch (Throwable ignored) {}
        }

        return sb.toString();
    }

    private static RecipeDisplayEntry findRecipe(RecipeCollection collection, RecipeDisplayId id) {
        if (collection == null || id == null) return null;
        return collection.getRecipes().stream().filter(entry -> entry.id().equals(id)).findFirst().orElse(null);
    }

    private static ContextMap getDisplayContext(RecipeBookComponent<?> comp) {
        Minecraft mc = comp != null ? ((AccessorRecipeBookComponent) comp).mcaccess$getMinecraft() : Minecraft.getInstance();
        return mc != null && mc.level != null ? SlotDisplayContext.fromLevel(mc.level) : null;
    }

    private static String getCurrentTabAnnouncement(RecipeBookComponent<?> comp) {
        List<RecipeBookTabButton> tabs = getVisibleTabs(comp);
        if (tabs.isEmpty()) return "";
        int idx = Math.max(0, Math.min(tabIndex, tabs.size() - 1));
        return tr("mcaccessibility.recipe_book.tab_item", idx + 1, tabs.size(), getCategoryName(tabs.get(idx).getCategory()));
    }

    private static String getFilterAnnouncement(RecipeBookComponent<?> comp) {
        AccessorRecipeBookComponent accComp = (AccessorRecipeBookComponent) comp;
        boolean filtering = accComp.mcaccess$isFiltering();
        String state = filtering
                ? accComp.mcaccess$getRecipeFilterName().getString()
                : tr("mcaccessibility.recipe_book.filter_all");
        return tr("mcaccessibility.recipe_book.filter_label", state);
    }

    private static String getPageStatusText(AccessorRecipeBookPage accPage) {
        return tr("mcaccessibility.recipe_book.page_status", accPage.mcaccess$getCurrentPage() + 1, Math.max(1, accPage.mcaccess$getTotalPages()));
    }

    private static void syncTabIndex(RecipeBookComponent<?> comp) {
        AccessorRecipeBookComponent accComp = (AccessorRecipeBookComponent) comp;
        RecipeBookTabButton selected = accComp.mcaccess$getSelectedTab();
        List<RecipeBookTabButton> visibleTabs = getVisibleTabs(comp);
        if (selected != null) {
            int idx = visibleTabs.indexOf(selected);
            if (idx >= 0) {
                tabIndex = idx;
                return;
            }
        }
        tabIndex = 0;
    }

    private static List<RecipeBookTabButton> getVisibleTabs(RecipeBookComponent<?> comp) {
        List<RecipeBookTabButton> result = new ArrayList<>();
        for (RecipeBookTabButton tab : ((AccessorRecipeBookComponent) comp).mcaccess$getTabButtons()) {
            if (tab.visible) {
                result.add(tab);
            }
        }
        return result;
    }

    private static List<RecipeButton> getVisibleRecipeButtons(AccessorRecipeBookPage accPage) {
        List<RecipeButton> result = new ArrayList<>();
        if (accPage == null) return result;
        for (RecipeButton btn : accPage.mcaccess$getButtons()) {
            if (btn.visible) {
                result.add(btn);
            }
        }
        return result;
    }

    private static RecipeBookComponent<?> getComponent(AbstractRecipeBookScreen<?> screen) {
        return ((AccessorAbstractRecipeBookScreen) screen).mcaccess$getRecipeBookComponent();
    }

    private static String getCategoryName(ExtendedRecipeBookCategory category) {
        if (category instanceof SearchRecipeBookCategory) {
            return tr("mcaccessibility.recipe_book.cat.search");
        }
        if (category == RecipeBookCategories.CRAFTING_BUILDING_BLOCKS) {
            return tr("mcaccessibility.recipe_book.cat.building_blocks");
        }
        if (category == RecipeBookCategories.CRAFTING_REDSTONE) {
            return tr("mcaccessibility.recipe_book.cat.redstone");
        }
        if (category == RecipeBookCategories.CRAFTING_EQUIPMENT) {
            return tr("mcaccessibility.recipe_book.cat.equipment");
        }
        if (category == RecipeBookCategories.CRAFTING_MISC || category == RecipeBookCategories.FURNACE_MISC
                || category == RecipeBookCategories.BLAST_FURNACE_MISC) {
            return tr("mcaccessibility.recipe_book.cat.misc");
        }
        if (category == RecipeBookCategories.FURNACE_FOOD || category == RecipeBookCategories.SMOKER_FOOD) {
            return tr("mcaccessibility.recipe_book.cat.food");
        }
        if (category == RecipeBookCategories.FURNACE_BLOCKS || category == RecipeBookCategories.BLAST_FURNACE_BLOCKS) {
            return tr("mcaccessibility.recipe_book.cat.blocks");
        }
        return category != null ? category.toString() : "";
    }

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }
}
