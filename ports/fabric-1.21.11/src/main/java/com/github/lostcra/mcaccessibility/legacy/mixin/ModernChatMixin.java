package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.compat.CompatSpeech;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
class ModernChatMixin {
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At("RETURN"))
    private void announceChat(Component message, MessageSignature signature, GuiMessageTag tag, CallbackInfo ci) {
        CompatSpeech.chat(message.getString());
    }
}
