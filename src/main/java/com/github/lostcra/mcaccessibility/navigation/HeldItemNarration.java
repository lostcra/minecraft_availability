package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.EnumSet;

public final class HeldItemNarration {
    private static final EnumMap<EquipmentSlot, EquippedItem> equipment = new EnumMap<>(EquipmentSlot.class);
    private static final EnumSet<EquipmentSlot> rightClickEquips = EnumSet.noneOf(EquipmentSlot.class);
    private static LocalPlayer lastPlayer;
    private static int selectedSlot;

    private HeldItemNarration() {}

    public static void onRightClickEquip(LocalPlayer player, EquipmentSlot slot) {
        if (player == lastPlayer && slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND) {
            rightClickEquips.add(slot);
        }
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        boolean samePlayer = player == lastPlayer;
        lastPlayer = player;
        if (!samePlayer) {
            equipment.clear();
            rightClickEquips.clear();
        }
        if (player == null) return;

        AccessibilityConfig config = AccessibilityConfig.get();
        boolean announce = samePlayer && config.isMasterEnabled() && config.isHeldItemNarrationEnabled()
                && client.gui.overlay() == null;
        MutableComponent message = Component.empty();

        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) continue;
            EquippedItem item = EquippedItem.of(player.getItemBySlot(slot));
            EquippedItem previous = equipment.put(slot, item);
            if (announce && item.name() != null && (!item.equals(previous) || rightClickEquips.contains(slot))) {
                append(message, Component.translatable("mcaccessibility.held_item.equipped", item.name()));
            }
        }
        rightClickEquips.clear();

        EquippedItem offHand = EquippedItem.of(player.getOffhandItem());
        EquippedItem previousOffHand = equipment.put(EquipmentSlot.OFFHAND, offHand);
        if (announce && !offHand.equals(previousOffHand)) {
            append(message, offHand.name() == null
                    ? Component.translatable("mcaccessibility.held_item.offhand_empty")
                    : Component.translatable("mcaccessibility.held_item.offhand_selected", offHand.name()));
        }

        if (!announce || client.gui.screen() == null) {
            EquippedItem mainHand = EquippedItem.of(player.getMainHandItem());
            EquippedItem previousMainHand = equipment.put(EquipmentSlot.MAINHAND, mainHand);
            int currentSlot = player.getInventory().getSelectedSlot();
            boolean changed = currentSlot != selectedSlot || !mainHand.equals(previousMainHand);
            selectedSlot = currentSlot;
            if (announce && changed) {
                append(message, mainHand.name() == null
                        ? Component.translatable("mcaccessibility.held_item.empty")
                        : Component.translatable("mcaccessibility.held_item.selected", mainHand.name()));
            }
        }

        if (!message.getSiblings().isEmpty()) {
            SpeechEngine.getInstance().speak(message.getString(), false);
        }
    }

    private static void append(MutableComponent message, Component part) {
        if (!message.getSiblings().isEmpty()) message.append(". ");
        message.append(part);
    }

    private record EquippedItem(Item item, Component name) {
        private static final EquippedItem EMPTY = new EquippedItem(null, null);

        private static EquippedItem of(ItemStack stack) {
            return stack.isEmpty() ? EMPTY : new EquippedItem(stack.getItem(), stack.getHoverName());
        }
    }
}
