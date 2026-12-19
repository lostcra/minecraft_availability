package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(AbstractContainerScreen.class)
public interface AccessorAbstractContainerScreen {
    @Invoker("getHoveredSlot")
    Slot mcaccess$getHoveredSlotAt(double x, double y);

    @Accessor("menu")
    AbstractContainerMenu mcaccess$getMenu();

    @Accessor("leftPos")
    void mcaccess$setLeftPos(int leftPos);

    @Accessor("leftPos")
    int mcaccess$getLeftPos();

    @Accessor("topPos")
    int mcaccess$getTopPos();

    @Accessor("imageWidth")
    int mcaccess$getImageWidth();

    @Invoker("slotClicked")
    void mcaccess$slotClicked(Slot slot, int slotId, int mouseButton, ContainerInput type);

    @Invoker("getTooltipFromContainerItem")
    List<Component> mcaccess$getTooltip(ItemStack stack);
}
