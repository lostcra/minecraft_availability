package com.github.lostcra.mcaccessibility.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.components.MultilineTextField$StringView")
public interface AccessorMultilineStringView {
    @Accessor("beginIndex") int mcaccess$getStart();
    @Accessor("endIndex") int mcaccess$getEnd();
}
