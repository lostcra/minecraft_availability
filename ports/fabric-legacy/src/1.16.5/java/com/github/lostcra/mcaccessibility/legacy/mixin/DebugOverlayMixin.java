package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.legacy.LegacyDebugNarration;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
abstract class DebugOverlayMixin {
    @Unique private List<String> mcaccess$left;
    @Unique private List<String> mcaccess$right;

    @ModifyVariable(method = "drawGameInformation", at = @At("STORE"), ordinal = 0)
    private List<String> captureGameInformation(List<String> lines) {
        if (LegacyDebugNarration.shouldReadOverlay(Minecraft.getInstance())) mcaccess$left = lines;
        return lines;
    }

    @ModifyVariable(method = "drawSystemInformation", at = @At("STORE"), ordinal = 0)
    private List<String> captureSystemInformation(List<String> lines) {
        if (mcaccess$left != null) mcaccess$right = lines;
        return lines;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void readOverlay(PoseStack pose, CallbackInfo ci) {
        if (mcaccess$left != null && mcaccess$right != null) {
            LegacyDebugNarration.readOverlay(mcaccess$left, mcaccess$right);
        }
        mcaccess$left = null;
        mcaccess$right = null;
    }
}
