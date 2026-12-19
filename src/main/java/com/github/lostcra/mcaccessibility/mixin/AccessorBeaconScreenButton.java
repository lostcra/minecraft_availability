package com.github.lostcra.mcaccessibility.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "net.minecraft.client.gui.screens.inventory.BeaconScreen$BeaconScreenButton")
public interface AccessorBeaconScreenButton {
    @Invoker("isSelected") boolean mcaccess$isSelected();
}
