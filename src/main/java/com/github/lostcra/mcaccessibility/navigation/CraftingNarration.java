package com.github.lostcra.mcaccessibility.navigation;

import net.minecraft.network.chat.Component;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.SlotDisplay;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class CraftingNarration {
    private CraftingNarration() {}

    static String describe(String position, String result, String availability, String ingredients) {
        List<String> parts = new ArrayList<>();
        if (!position.isEmpty()) parts.add(position);
        parts.add(tr("result", result));
        if (!availability.isEmpty()) parts.add(availability);
        if (!ingredients.isEmpty()) parts.add(tr("ingredients", ingredients));
        return String.join(". ", parts);
    }

    static String resultName(ItemStack stack) {
        if (stack.isEmpty()) return tr("unknown_result");
        String name = stack.getHoverName().getString();
        return stack.getCount() > 1 ? tr("quantity", name, stack.getCount()) : name;
    }

    static String availability(boolean craftable) {
        return tr(craftable ? "available" : "missing");
    }

    static String ingredients(RecipeDisplayEntry entry, ContextMap context) {
        if (entry == null) return "";
        List<SlotDisplay> displays = entry.craftingRequirements().orElse(List.of()).stream()
                .map(Ingredient::display).toList();
        if (displays.isEmpty() && entry.display() instanceof FurnaceRecipeDisplay furnace) {
            displays = List.of(furnace.ingredient());
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (SlotDisplay display : displays) {
            List<String> names = display.resolveForStacks(context).stream()
                    .filter(stack -> !stack.isEmpty())
                    .map(stack -> stack.getHoverName().getString())
                    .distinct().toList();
            if (names.isEmpty()) continue;
            String name = names.size() == 1 ? names.getFirst()
                    : tr("alternatives", names.getFirst(), names.size() - 1);
            counts.merge(name, 1, Integer::sum);
        }
        return String.join(", ", counts.entrySet().stream()
                .map(entryCount -> entryCount.getValue() == 1 ? entryCount.getKey()
                        : tr("quantity", entryCount.getKey(), entryCount.getValue()))
                .toList());
    }

    static String tr(String key, Object... args) {
        return Component.translatable("mcaccessibility.crafting." + key, args).getString();
    }
}
