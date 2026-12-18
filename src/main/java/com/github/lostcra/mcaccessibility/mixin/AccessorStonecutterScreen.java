package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(StonecutterScreen.class)
public interface AccessorStonecutterScreen {
    @Accessor("startIndex")
    int mcaccess$getStartIndex();

    @Accessor("startIndex")
    void mcaccess$setStartIndex(int index);

    @Accessor("scrollOffs")
    void mcaccess$setScrollOffs(float offs);

    @Accessor("displayRecipes")
    boolean mcaccess$isDisplayRecipes();

    @Invoker("getOffscreenRows")
    int mcaccess$getOffscreenRows();
}
