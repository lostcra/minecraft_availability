package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

public final class HeldItemNarration {
    private LocalPlayer lastPlayer;
    private Item lastItem;
    private Component lastName;

    public void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            lastPlayer = null;
            lastItem = null;
            lastName = null;
            return;
        }

        AccessibilityConfig config = AccessibilityConfig.get();
        boolean enabled = config.isMasterEnabled() && config.isHeldItemNarrationEnabled();
        boolean samePlayer = player == lastPlayer;
        if (samePlayer && enabled && (client.gui.screen() != null || client.gui.overlay() != null)) {
            return;
        }

        ItemStack stack = player.getMainHandItem();
        Item item = stack.isEmpty() ? null : stack.getItem();
        Component name = item == null ? null : stack.getHoverName();
        boolean changed = item != lastItem || !Objects.equals(name, lastName);
        lastPlayer = player;
        lastItem = item;
        lastName = name;

        if (samePlayer && enabled && changed) {
            Component message = name == null
                    ? Component.translatable("mcaccessibility.held_item.empty")
                    : Component.translatable("mcaccessibility.held_item.selected", name);
            SpeechEngine.getInstance().speak(message.getString(), false);
        }
    }
}
