package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.compat.CompatSpeech;
import com.github.lostcra.mcaccessibility.legacy.ContainerInput;
import com.github.lostcra.mcaccessibility.navigation.LegacyInventoryNavigator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class ModernContainerMixin implements ContainerInput {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow protected abstract void slotClicked(Slot slot, int slotIndex, int mouseButton, ClickType click);
    @Unique private LegacyInventoryNavigator mcaccess$navigation;

    @Override
    public void mcaccess$startNavigation() {
        mcaccess$navigation = new LegacyInventoryNavigator((AbstractContainerScreen<?>) (Object) this,
                CompatSpeech::isEnabled, CompatSpeech::speak, EditBox::setFocused);
        mcaccess$navigation.start();
    }

    @Override
    public boolean mcaccess$handleKey(int key, int modifiers) {
        if (mcaccess$navigation == null) mcaccess$startNavigation();
        Slot slot = mcaccess$navigation.selection();
        ClickType click = mcaccess$navigation.clickType(key, modifiers);
        if (slot != null && click != null) {
            int button = (modifiers & GLFW.GLFW_MOD_CONTROL) == 0 ? 0 : 1;
            slotClicked(slot, slot.index, button, click);
            mcaccess$navigation.announce(slot);
            return true;
        }
        return mcaccess$navigation.keyPressed(key, modifiers);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void drawSelection(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Slot slot = mcaccess$navigation == null ? null : mcaccess$navigation.selection();
        if (slot == null) return;
        int x = leftPos + slot.x - 1;
        int y = topPos + slot.y - 1;
        int outline = 0xFFFFFFFF;
        graphics.fill(x, y, x + 18, y + 1, outline);
        graphics.fill(x, y + 17, x + 18, y + 18, outline);
        graphics.fill(x, y + 1, x + 1, y + 17, outline);
        graphics.fill(x + 17, y + 1, x + 18, y + 17, outline);
    }
}
