package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.TextCursorNarration;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.StructureBlockEditScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StructureBlockEditScreen.class)
public class MixinStructureBlockEditor {
    @Shadow @Final private StructureBlockEntity structure;
    @Shadow private Button rot0Button;
    @Shadow private Button rot90Button;
    @Shadow private Button rot180Button;
    @Shadow private Button rot270Button;

    @Redirect(method = "init", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/network/chat/Component;literal(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent narrateControlName(String text) {
        if (!TextCursorNarration.enabled()) return Component.literal(text);
        return switch (text) {
            case "MODE" -> Component.translatable("mcaccessibility.block_editor.mode");
            case "MIRROR" -> Component.translatable("mcaccessibility.block_editor.mirror");
            default -> Component.literal(text);
        };
    }

    @Redirect(method = "init", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/components/Button;builder(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/components/Button$OnPress;)Lnet/minecraft/client/gui/components/Button$Builder;"))
    private Button.Builder narrateRotationButton(Component label, Button.OnPress action) {
        var builder = Button.builder(label, action);
        if (TextCursorNarration.enabled() && label.getString().matches("0|90|180|270")) {
            builder.createNarration(original -> Component.translatable("mcaccessibility.block_editor.rotation",
                    label, mcaccess$currentRotation()));
        }
        return builder;
    }

    @Inject(method = "updateDirectionButtons", at = @At("RETURN"))
    private void narrateRotationChange(CallbackInfo ci) {
        var screen = (StructureBlockEditScreen) (Object) this;
        var focused = screen.getFocused();
        if (TextCursorNarration.enabled() && (focused == rot0Button || focused == rot90Button
                || focused == rot180Button || focused == rot270Button)) {
            TextCursorNarration.speak(Component.translatable("mcaccessibility.block_editor.rotation_selected",
                    mcaccess$currentRotation()).getString());
        }
    }

    @Unique
    private int mcaccess$currentRotation() {
        return switch (structure.getRotation()) {
            case NONE -> 0;
            case CLOCKWISE_90 -> 90;
            case CLOCKWISE_180 -> 180;
            case COUNTERCLOCKWISE_90 -> 270;
        };
    }
}
