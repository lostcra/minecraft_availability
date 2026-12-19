package com.github.lostcra.mcaccessibility.navigation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CrafterSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.NonInteractiveResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.entity.player.Inventory;

final class WorkstationSlots {
    private WorkstationSlots() {}

    static String label(AbstractContainerMenu menu, Slot slot) {
        int index = slot.index;
        if (menu instanceof LoomMenu loom) {
            if (slot == loom.getBannerSlot()) return tr("banner");
            if (slot == loom.getDyeSlot()) return tr("dye");
            if (slot == loom.getPatternSlot()) return tr("pattern");
            if (slot == loom.getResultSlot()) return tr("result");
            return "";
        }
        return switch (menu) {
            case AbstractCraftingMenu crafting -> slot == crafting.getResultSlot() ? tr("result") : "";
            case AbstractFurnaceMenu ignored -> switch (index) {
                case AbstractFurnaceMenu.INGREDIENT_SLOT -> tr("ingredient");
                case AbstractFurnaceMenu.FUEL_SLOT -> tr("fuel");
                case AbstractFurnaceMenu.RESULT_SLOT -> tr("result");
                default -> "";
            };
            case StonecutterMenu ignored -> switch (index) {
                case StonecutterMenu.INPUT_SLOT -> tr("ingredient");
                case StonecutterMenu.RESULT_SLOT -> tr("result");
                default -> "";
            };
            case EnchantmentMenu ignored -> switch (index) {
                case 0 -> tr("enchant_item");
                case 1 -> tr("lapis");
                default -> "";
            };
            case MerchantMenu ignored -> switch (index) {
                case 0, 1 -> tr("trade_payment", index + 1);
                case 2 -> tr("result");
                default -> "";
            };
            case AbstractMountInventoryMenu ignored -> switch (index) {
                case 0 -> tr("mount_saddle");
                case 1 -> tr("mount_armor");
                default -> slot.container instanceof Inventory ? "" : tr("mount_storage", slot.getContainerSlot() + 1);
            };
            case SmithingMenu ignored -> switch (index) {
                case SmithingMenu.TEMPLATE_SLOT -> tr("template");
                case SmithingMenu.BASE_SLOT -> tr("base_item");
                case SmithingMenu.ADDITIONAL_SLOT -> tr("material");
                case SmithingMenu.RESULT_SLOT -> tr("result");
                default -> "";
            };
            case AnvilMenu ignored -> switch (index) {
                case AnvilMenu.INPUT_SLOT -> tr("base_item");
                case AnvilMenu.ADDITIONAL_SLOT -> tr("repair_material");
                case AnvilMenu.RESULT_SLOT -> tr("result");
                default -> "";
            };
            case GrindstoneMenu ignored -> switch (index) {
                case GrindstoneMenu.INPUT_SLOT, GrindstoneMenu.ADDITIONAL_SLOT -> tr("equipment", index + 1);
                case GrindstoneMenu.RESULT_SLOT -> tr("result");
                default -> "";
            };
            case CartographyTableMenu ignored -> switch (index) {
                case CartographyTableMenu.MAP_SLOT -> tr("map");
                case CartographyTableMenu.ADDITIONAL_SLOT -> tr("material");
                case CartographyTableMenu.RESULT_SLOT -> tr("result");
                default -> "";
            };
            case BrewingStandMenu ignored -> switch (index) {
                case 0, 1, 2 -> tr("bottle", index + 1);
                case 3 -> tr("ingredient");
                case 4 -> tr("fuel");
                default -> "";
            };
            case CrafterMenu ignored -> slot instanceof NonInteractiveResultSlot ? tr("preview") : "";
            case null, default -> "";
        };
    }

    static String status(AbstractContainerMenu menu, Slot slot) {
        if (menu instanceof AnvilMenu anvil && slot.index == AnvilMenu.RESULT_SLOT && anvil.getCost() > 0) {
            var player = Minecraft.getInstance().player;
            if (anvil.getCost() >= 40 && player != null && !player.hasInfiniteMaterials()) {
                return I18n.get("container.repair.expensive");
            }
            return tr("anvil_cost", anvil.getCost());
        }
        if (menu instanceof SmithingMenu smithing && slot.index == SmithingMenu.RESULT_SLOT && smithing.hasRecipeError()) {
            return tr("smithing_invalid");
        }
        if (menu instanceof AbstractFurnaceMenu furnace && slot.index <= AbstractFurnaceMenu.RESULT_SLOT
                && furnace.getBurnProgress() > 0.0f) {
            return tr("smelting_progress", Math.round(furnace.getBurnProgress() * 100.0f));
        }
        if (menu instanceof BrewingStandMenu brewing && slot.index <= 4) {
            return brewing.getBrewingTicks() > 0 ? tr("brewing_time", (brewing.getBrewingTicks() + 19) / 20) : "";
        }
        if (menu instanceof CrafterMenu crafter && slot instanceof CrafterSlot) {
            return tr(crafter.isSlotDisabled(slot.index) ? "disabled" : "enabled");
        }
        return "";
    }

    private static String tr(String key, Object... args) {
        return I18n.get("mcaccessibility.workstation.slot." + key, args);
    }
}
