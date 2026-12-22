package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.navigation.InventoryNavigator;
import com.github.lostcra.mcaccessibility.navigation.InventoryExtensions;
import com.github.lostcra.mcaccessibility.navigation.RecipeBookNavigator;
import com.github.lostcra.mcaccessibility.navigation.StonecutterNavigator;
import com.github.lostcra.mcaccessibility.navigation.WorkstationOptions;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public class MixinAbstractContainerScreen {
    @Shadow protected Slot hoveredSlot;
    @Shadow protected int leftPos;
    @Shadow protected int topPos;

    @Unique private int mcaccess$lastMouseX = Integer.MIN_VALUE;
    @Unique private int mcaccess$lastMouseY = Integer.MIN_VALUE;

    @Inject(method = "init", at = @At("RETURN"))
    private void onInit(CallbackInfo ci) {
        if ((Object) this instanceof CreativeModeInventoryScreen) return;
        AccessibilityConfig config = AccessibilityConfig.get();
        if (config.isMasterEnabled() && (config.isInventoryNarrationEnabled() || config.isKeyboardInventoryNav())) {
            InventoryNavigator.onScreenOpened((AbstractContainerScreen<?>) (Object) this);
        }
    }

    @Inject(method = "containerTick", at = @At("HEAD"))
    private void onContainerTick(CallbackInfo ci) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled()) return;
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        if (config.isInventoryNarrationEnabled() || config.isKeyboardInventoryNav()) {
            InventoryNavigator.onScreenOpened(screen);
            InventoryNavigator.onSlotHoverChanged(screen, hoveredSlot);
        }
        if (config.isInventoryNarrationEnabled() && screen instanceof AbstractRecipeBookScreen<?> rbs) {
            RecipeBookNavigator.onTick(rbs);
        }
        WorkstationOptions.onTick(screen);
    }

    @Inject(method = "extractContents", at = @At("RETURN"))
    private void onExtractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        if (mcaccess$lastMouseX != Integer.MIN_VALUE
                && (mcaccess$lastMouseX != mouseX || mcaccess$lastMouseY != mouseY) && hoveredSlot != null) {
            InventoryNavigator.onMouseMovedOverSlot(screen, hoveredSlot);
        }
        mcaccess$lastMouseX = mouseX;
        mcaccess$lastMouseY = mouseY;

        InventoryNavigator.drawAddonFocus(screen, graphics);

        Slot slot = InventoryNavigator.getKeyboardFocus(screen);
        if (slot != null) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.outline(x - 2, y - 2, 20, 20, 0xFF202020);
            graphics.outline(x - 1, y - 1, 18, 18, 0xFFFFFFFF);
        } else if (WorkstationOptions.hasWidgetFocus(screen) && screen.getFocused() instanceof AbstractButton button) {
            graphics.outline(button.getX() - 2, button.getY() - 2, button.getWidth() + 4, button.getHeight() + 4, 0xFF202020);
            graphics.outline(button.getX() - 1, button.getY() - 1, button.getWidth() + 2, button.getHeight() + 2, 0xFFFFFFFF);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        InventoryNavigator.cancelShiftTap();
        AccessibilityConfig config = AccessibilityConfig.get();
        if (config.isMasterEnabled() && (config.isInventoryNarrationEnabled() || config.isKeyboardInventoryNav())) {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
            WorkstationOptions.onMouseClicked(screen);
            Slot slot = ((AccessorAbstractContainerScreen) screen).mcaccess$getHoveredSlotAt(event.x(), event.y());
            InventoryNavigator.onMouseClickedSlot(screen, slot);
        }
    }

    @Redirect(method = {"keyPressed", "checkHotbarKeyPressed"}, at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hoveredSlot:Lnet/minecraft/world/inventory/Slot;"))
    private Slot useFocusedSlotForKeyboardShortcut(AbstractContainerScreen<?> screen) {
        Slot slot = InventoryNavigator.getKeyboardFocus(screen);
        return slot != null ? slot : hoveredSlot;
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void onKeyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled() || !config.isKeyboardInventoryNav()) {
            return;
        }

        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;

        if (InventoryExtensions.capturesKeyboard(screen)) return;
        if (InventoryNavigator.addonKey(screen, event) || WorkstationOptions.handleKey(screen, event)) {
            cir.setReturnValue(true);
            return;
        }

        if (screen instanceof StonecutterScreen sc && StonecutterNavigator.isActive()) {
            if (StonecutterNavigator.handleKeyPressed(sc, event)) {
                cir.setReturnValue(true);
                return;
            }
        }

        if (event.isLeft() || event.key() == InputConstants.KEY_LEFT) {
            InventoryNavigator.navigate(screen, -1, 0);
            cir.setReturnValue(true);
            return;
        }

        if (event.isRight() || event.key() == InputConstants.KEY_RIGHT) {
            InventoryNavigator.navigate(screen, 1, 0);
            cir.setReturnValue(true);
            return;
        }

        if (event.isUp() || event.key() == InputConstants.KEY_UP) {
            InventoryNavigator.navigate(screen, 0, -1);
            cir.setReturnValue(true);
            return;
        }

        if (event.isDown() || event.key() == InputConstants.KEY_DOWN) {
            InventoryNavigator.navigate(screen, 0, 1);
            cir.setReturnValue(true);
            return;
        }

        if (event.isCycleFocus() || event.key() == InputConstants.KEY_TAB) {
            InventoryNavigator.cycleBlock(screen, !event.hasShiftDown());
            cir.setReturnValue(true);
            return;
        }

        if (event.isConfirmation() || event.key() == InputConstants.KEY_SPACE || event.key() == InputConstants.KEY_RETURN) {
            if (event.hasControlDown()) {
                InventoryNavigator.interactSecondary(screen);
            } else {
                InventoryNavigator.interact(screen, event.hasShiftDown());
            }
            cir.setReturnValue(true);
            return;
        }

        if (event.key() == InputConstants.KEY_R || event.keycode() == InputConstants.KEYCODE_R) {
            InventoryNavigator.repeatCurrent(screen);
            cir.setReturnValue(true);
        }
    }
}
