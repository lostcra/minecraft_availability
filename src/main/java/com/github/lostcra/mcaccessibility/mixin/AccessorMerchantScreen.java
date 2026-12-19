package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MerchantScreen.class)
public interface AccessorMerchantScreen {
    @Accessor("shopItem") int mcaccess$getShopItem();
    @Accessor("shopItem") void mcaccess$setShopItem(int index);
    @Accessor("scrollOff") int mcaccess$getScrollOff();
    @Accessor("scrollOff") void mcaccess$setScrollOff(int index);
    @Invoker("postButtonClick") void mcaccess$selectTrade();
}
