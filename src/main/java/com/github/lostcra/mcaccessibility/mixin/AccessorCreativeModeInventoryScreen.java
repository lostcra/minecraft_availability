package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CreativeModeInventoryScreen.class)
public interface AccessorCreativeModeInventoryScreen {
    @Accessor("selectedTab")
    static CreativeModeTab mcaccess$getSelectedTab() {
        throw new AssertionError();
    }

    @Accessor("searchBox")
    EditBox mcaccess$getSearchBox();

    @Accessor("destroyItemSlot")
    Slot mcaccess$getDestroyItemSlot();

    @Invoker("selectTab")
    void mcaccess$selectTab(CreativeModeTab tab);

    @Invoker("getTabX")
    int mcaccess$getTabX(CreativeModeTab tab);

    @Invoker("getTabY")
    int mcaccess$getTabY(CreativeModeTab tab);
}
