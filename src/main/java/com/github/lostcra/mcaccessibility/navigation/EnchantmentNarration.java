package com.github.lostcra.mcaccessibility.navigation;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

final class EnchantmentNarration {
    private EnchantmentNarration() {}

    static String level(Holder<Enchantment> enchantment, int level) {
        return Component.translatable("mcaccessibility.enchant.level", enchantment.value().description(), level).getString();
    }

    static String tooltipLine(ItemStack stack, Component line) {
        String text = line.getString().trim();
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            if (Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString().equals(text)) {
                return level(entry.getKey(), entry.getIntValue());
            }
        }
        return text;
    }

    static String additions(ItemStack before, ItemStack result) {
        var old = EnchantmentHelper.getEnchantmentsForCrafting(before);
        return String.join(". ", EnchantmentHelper.getEnchantmentsForCrafting(result).entrySet().stream()
                .filter(entry -> entry.getIntValue() > old.getLevel(entry.getKey()))
                .map(entry -> level(entry.getKey(), entry.getIntValue()))
                .toList());
    }
}
