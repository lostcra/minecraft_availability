package com.github.lostcra.mcaccessibility.mixin;

import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(TutorialToast.class)
public interface AccessorTutorialToast {
    @Accessor("lines")
    List<FormattedCharSequence> mcaccess$getLines();
}
