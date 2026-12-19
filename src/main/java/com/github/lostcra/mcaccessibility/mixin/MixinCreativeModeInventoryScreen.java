package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.navigation.InventoryNavigator;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Comparator;
import java.util.List;

@Mixin(CreativeModeInventoryScreen.class)
public class MixinCreativeModeInventoryScreen {
    @Unique private boolean mcaccess$choosingWithKeyboard;
    @Unique private CreativeModeTab mcaccess$lastTab;

    @Redirect(method = "handleHotbarLoadOrSave", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/GameNarrator;saySystemNow(Lnet/minecraft/network/chat/Component;)V"))
    private static void narrateSavedHotbar(GameNarrator narrator, Component vanilla, Minecraft minecraft,
                                          int index, boolean load, boolean save) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (config.isMasterEnabled() && config.isInventoryNarrationEnabled()) {
            SpeechEngine.getInstance().speak(Component.translatable("mcaccessibility.creative.hotbar_saved", index + 1).getString(), true);
        } else if (!config.isMasterEnabled()) {
            narrator.saySystemNow(vanilla);
        }
    }

    @Inject(method = "handleHotbarLoadOrSave", at = @At("RETURN"))
    private static void narrateLoadedHotbar(Minecraft minecraft, int index, boolean load, boolean save, CallbackInfo ci) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (load && config.isMasterEnabled() && config.isInventoryNarrationEnabled()) {
            boolean empty = minecraft.getHotbarManager().get(index).isEmpty();
            String key = empty ? "mcaccessibility.creative.hotbar_loaded_empty" : "mcaccessibility.creative.hotbar_loaded";
            SpeechEngine.getInstance().speak(Component.translatable(key, index + 1).getString(), true);
        }
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void onCreativeInit(CallbackInfo ci) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (config.isMasterEnabled() && (config.isKeyboardInventoryNav() || config.isInventoryNarrationEnabled())) {
            CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
            InventoryNavigator.onScreenOpened(screen);
            if (InventoryNavigator.hasCreativeTabsFocus(screen)) InventoryNavigator.clearCreativeSearchFocus(screen);
        }
    }

    @Inject(method = "selectTab", at = @At("RETURN"))
    private void onCreativeTabSelected(CreativeModeTab requested, CallbackInfo ci) {
        CreativeModeTab selected = AccessorCreativeModeInventoryScreen.mcaccess$getSelectedTab();
        if (selected == mcaccess$lastTab) return;
        mcaccess$lastTab = selected;
        AccessibilityConfig config = AccessibilityConfig.get();
        if (config.isMasterEnabled() && (config.isKeyboardInventoryNav() || config.isInventoryNarrationEnabled())) {
            InventoryNavigator.onCreativeTabChanged((CreativeModeInventoryScreen) (Object) this, mcaccess$choosingWithKeyboard);
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onCreativeKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled() || !config.isKeyboardInventoryNav()) return;
        CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
        int key = event.key();
        if (event.isCycleFocus() || key == InputConstants.KEY_TAB) {
            InventoryNavigator.cycleBlock(screen, !event.hasShiftDown());
            cir.setReturnValue(true);
            return;
        }
        if (InventoryNavigator.hasCreativeSearchFocus(screen)) {
            if (key == InputConstants.KEY_RETURN) {
                if (InventoryNavigator.hasCreativeResults(screen)) {
                    InventoryNavigator.cycleBlock(screen, true);
                } else if (config.isInventoryNarrationEnabled()) {
                    SpeechEngine.getInstance().speak(Component.translatable("mcaccessibility.creative.no_results").getString(), true);
                }
                cir.setReturnValue(true);
            }
            return;
        }
        boolean tabsFocused = InventoryNavigator.hasCreativeTabsFocus(screen);
        if (key == InputConstants.KEY_PAGEUP || key == InputConstants.KEY_PAGEDOWN) {
            if (tabsFocused) {
                mcaccess$stepTab(screen, key == InputConstants.KEY_PAGEDOWN ? 1 : -1, false);
            } else if (screen.mouseScrolled(0, 0, 0, key == InputConstants.KEY_PAGEDOWN ? -5 : 5)) {
                InventoryNavigator.onCreativeCatalogScrolled(screen);
            }
            cir.setReturnValue(true);
            return;
        }
        if (!tabsFocused) return;
        if (event.isLeft() || event.isRight() || event.isUp() || event.isDown()) {
            boolean vertical = event.isUp() || event.isDown();
            mcaccess$stepTab(screen, event.isLeft() || event.isUp() ? -1 : 1, vertical);
            cir.setReturnValue(true);
        } else if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            InventoryNavigator.cycleBlock(screen, true);
            cir.setReturnValue(true);
        } else if (key == InputConstants.KEY_R || event.keycode() == InputConstants.KEYCODE_R) {
            InventoryNavigator.announceCreativeTab();
            cir.setReturnValue(true);
        }
    }

    @Unique
    private void mcaccess$stepTab(CreativeModeInventoryScreen screen, int step, boolean vertical) {
        AccessorCreativeModeInventoryScreen access = (AccessorCreativeModeInventoryScreen) screen;
        CreativeModeTab current = AccessorCreativeModeInventoryScreen.mcaccess$getSelectedTab();
        List<CreativeModeTab> tabs = CreativeModeTabs.tabs().stream()
                .sorted(Comparator.comparing(CreativeModeTab::row).thenComparingInt(access::mcaccess$getTabX)).toList();
        if (tabs.isEmpty()) return;
        CreativeModeTab next;
        if (vertical) {
            int currentX = access.mcaccess$getTabX(current);
            int currentY = access.mcaccess$getTabY(current);
            next = tabs.stream().filter(tab -> (access.mcaccess$getTabY(tab) - currentY) * step > 0)
                    .min(Comparator.comparingInt(tab -> Math.abs(access.mcaccess$getTabX(tab) - currentX)))
                    .orElse(current);
        } else {
            next = tabs.get(Math.floorMod(tabs.indexOf(current) + step, tabs.size()));
        }
        if (next == current) return;
        mcaccess$choosingWithKeyboard = true;
        try {
            access.mcaccess$selectTab(next);
            InventoryNavigator.clearCreativeSearchFocus(screen);
        } finally {
            mcaccess$choosingWithKeyboard = false;
        }
    }

    @Inject(method = "extractTabButton", at = @At("RETURN"))
    private void onCreativeTabRendered(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                       CreativeModeTab tab, CallbackInfo ci) {
        CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
        AccessibilityConfig config = AccessibilityConfig.get();
        if (tab != AccessorCreativeModeInventoryScreen.mcaccess$getSelectedTab() || !config.isMasterEnabled()
                || !config.isKeyboardInventoryNav() || !InventoryNavigator.hasCreativeTabsFocus(screen)) return;
        AccessorAbstractContainerScreen container = (AccessorAbstractContainerScreen) screen;
        AccessorCreativeModeInventoryScreen creative = (AccessorCreativeModeInventoryScreen) screen;
        int x = container.mcaccess$getLeftPos() + creative.mcaccess$getTabX(tab);
        int y = container.mcaccess$getTopPos() + creative.mcaccess$getTabY(tab)
                + (tab.row() == CreativeModeTab.Row.TOP ? 4 : -4);
        graphics.outline(x + 1, y + 3, 24, 25, 0xFF202020);
        graphics.outline(x + 2, y + 4, 22, 23, 0xFFFFFFFF);
    }
}
