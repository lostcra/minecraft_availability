package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractWidget.class)
public interface AccessorAbstractWidget {
    @Invoker("createNarrationMessage") MutableComponent mcaccess$getNarrationMessage();
}
