package com.github.lostcra.mcaccessibility.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.screens.inventory.BeaconScreen$BeaconPowerButton")
public interface AccessorBeaconPowerButton {
    @Accessor("isPrimary") boolean mcaccess$isPrimary();
    @Accessor("tier") int mcaccess$getTier();
}
