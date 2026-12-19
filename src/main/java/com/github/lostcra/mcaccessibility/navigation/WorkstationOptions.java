package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.LoomMenu;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class WorkstationOptions {
    static final String BLOCK_ID = "workstation_options";
    private static WeakReference<AbstractContainerScreen<?>> focused = new WeakReference<>(null);
    private static int selected;
    private static PendingEnchantment pending;

    private record PendingEnchantment(WeakReference<EnchantmentScreen> screen, ItemStack before, long expiresAt) {}

    private WorkstationOptions() {}

    static boolean supports(AbstractContainerScreen<?> screen) {
        return screen instanceof EnchantmentScreen || screen instanceof LoomScreen;
    }

    static boolean hasFocus(AbstractContainerScreen<?> screen) {
        return focused.get() == screen;
    }

    static String label(AbstractContainerScreen<?> screen) {
        return tr(screen instanceof EnchantmentScreen ? "enchant.options" : "loom.options");
    }

    static void reset() {
        focused.clear();
        pending = null;
    }

    public static void onMouseClicked(AbstractContainerScreen<?> screen) {
        if (focused.get() == screen) focused.clear();
    }

    static void enter(AbstractContainerScreen<?> screen) {
        focused = new WeakReference<>(screen);
        selected = screen instanceof LoomScreen loom ? Math.max(0, loom.getMenu().getSelectedBannerPatternIndex()) : 0;
        SpeechEngine.getInstance().speak(label(screen) + ". " + describe(screen), true);
    }

    private static int count(AbstractContainerScreen<?> screen) {
        return switch (screen) {
            case EnchantmentScreen enchant -> enchant.getMenu().costs.length;
            case LoomScreen loom -> hasMaxPatterns(loom.getMenu()) ? 0 : loom.getMenu().getSelectablePatterns().size();
            default -> 0;
        };
    }

    public static boolean handleKey(AbstractContainerScreen<?> screen, KeyEvent event) {
        if (focused.get() != screen) return false;
        int key = event.key();
        if (event.isCycleFocus() || key == InputConstants.KEY_TAB || key == InputConstants.KEY_ESCAPE) {
            focused.clear();
            InventoryNavigator.moveFromVirtualBlock(screen, BLOCK_ID, key != InputConstants.KEY_ESCAPE && !event.hasShiftDown());
            return true;
        }

        int total = count(screen);
        int step = 0;
        if (event.isLeft() || event.isUp()) step = -1;
        if (event.isRight() || event.isDown()) step = 1;
        if (total > 0) {
            selected = Math.min(selected, total - 1);
            if (step != 0) selected = Math.floorMod(selected + step, total);
        }

        if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            if (!event.hasControlDown() && !event.hasAltDown()) activate(screen, total);
            return true;
        }
        if (step != 0 || key == InputConstants.KEY_R || event.keycode() == InputConstants.KEYCODE_R) {
            SpeechEngine.getInstance().speak(describe(screen), true);
            return true;
        }
        return false;
    }

    private static String describe(AbstractContainerScreen<?> screen) {
        if (screen instanceof EnchantmentScreen enchant) return describeEnchantment(enchant);
        LoomMenu menu = ((LoomScreen) screen).getMenu();
        if (hasMaxPatterns(menu)) return tr("loom.full_banner");
        if (menu.getSelectablePatterns().isEmpty()) return tr("loom.empty");
        String pattern = patternName(menu, selected);
        List<String> materials = new ArrayList<>();
        if (AccessibilityConfig.get().isDetailedTooltips()) {
            for (var slot : List.of(menu.getBannerSlot(), menu.getDyeSlot(), menu.getPatternSlot())) {
                if (slot.hasItem()) materials.add(slot.getItem().getHoverName().getString());
            }
        }
        String state = menu.getSelectedBannerPatternIndex() == selected
                ? tr("loom.selected") : CraftingNarration.availability(true);
        return CraftingNarration.describe(tr("loom.position", selected + 1, count(screen)),
                pattern, state, String.join(", ", materials));
    }

    private static String patternName(LoomMenu menu, int index) {
        var pattern = menu.getSelectablePatterns().get(index).value();
        var color = menu.getDyeSlot().getItem().get(DataComponents.DYE);
        if (color != null) {
            return Component.translatableWithFallback(pattern.translationKey() + "." + color.getName(),
                    pattern.assetId().getPath().replace('_', ' ')).getString();
        }
        return pattern.assetId().getPath().replace('_', ' ');
    }

    private static boolean hasMaxPatterns(LoomMenu menu) {
        var layers = menu.getBannerSlot().getItem().get(DataComponents.BANNER_PATTERNS);
        return layers != null && layers.layers().size() >= 6;
    }

    private static String describeEnchantment(EnchantmentScreen screen) {
        EnchantmentMenu menu = screen.getMenu();
        String position = tr("enchant.position", selected + 1, menu.costs.length);
        if (menu.getSlot(0).getItem().isEmpty()) return position + ". " + tr("enchant.no_item");
        if (menu.costs[selected] <= 0) return position + ". " + tr("enchant.unavailable");
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        String clue = tr("enchant.unknown");
        if (mc.level != null && menu.enchantClue[selected] >= 0 && menu.levelClue[selected] > 0) {
            clue = mc.level.registryAccess().lookup(Registries.ENCHANTMENT)
                    .flatMap(registry -> registry.get(menu.enchantClue[selected]))
                    .map(holder -> Enchantment.getFullname(holder, menu.levelClue[selected]).getString())
                    .orElse(clue);
        }
        if (player != null && player.hasInfiniteMaterials()) {
            return position + ". " + tr("enchant.preview", clue) + ". " + tr("enchant.free");
        }
        int level = player != null ? player.experienceLevel : 0;
        int lapis = menu.getGoldCount();
        int spent = selected + 1;
        String availability = level >= menu.costs[selected] && lapis >= spent
                ? tr("enchant.ready") : tr("enchant.requirements_missing");
        return position + ". " + tr("enchant.preview", clue) + ". "
                + tr("enchant.cost", menu.costs[selected], spent, spent, level, lapis) + ". " + availability;
    }

    private static void activate(AbstractContainerScreen<?> screen, int total) {
        if (total == 0) {
            SpeechEngine.getInstance().speak(describe(screen), true);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || mc.player.containerMenu != screen.getMenu()) return;

        if (screen instanceof EnchantmentScreen enchant) {
            EnchantmentMenu menu = enchant.getMenu();
            if (pending != null && pending.screen().get() == enchant) return;
            ItemStack before = menu.getSlot(0).getItem().copy();
            if (!menu.clickMenuButton(mc.player, selected)) {
                SpeechEngine.getInstance().speak(describe(screen), true);
                return;
            }
            pending = new PendingEnchantment(new WeakReference<>(enchant), before,
                    System.nanoTime() + TimeUnit.SECONDS.toNanos(4));
            mc.gameMode.handleInventoryButtonClick(menu.containerId, selected);
            SpeechEngine.getInstance().speak(tr("enchant.requested"), true);
        } else if (screen instanceof LoomScreen loom) {
            LoomMenu menu = loom.getMenu();
            String pattern = patternName(menu, selected);
            if (menu.clickMenuButton(mc.player, selected)) {
                mc.gameMode.handleInventoryButtonClick(menu.containerId, selected);
                String message = menu.getResultSlot().hasItem() ? tr("loom.applied", pattern) : describe(screen);
                SpeechEngine.getInstance().speak(message, true);
            }
        }
    }

    public static void onTick(AbstractContainerScreen<?> screen) {
        if (pending == null || pending.screen().get() != screen) return;
        ItemStack result = screen.getMenu().getSlot(0).getItem();
        ItemStack before = pending.before();
        var enchantments = EnchantmentHelper.getEnchantmentsForCrafting(result);
        if (EnchantmentHelper.hasAnyEnchantments(result)
                && (ItemStack.isSameItem(before, result) || before.is(Items.BOOK) && result.is(Items.ENCHANTED_BOOK))
                && !enchantments.equals(EnchantmentHelper.getEnchantmentsForCrafting(before))) {
            pending = null;
            String names = String.join(", ", enchantments.entrySet().stream()
                    .map(entry -> Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString())
                    .toList());
            SpeechEngine.getInstance().speak(tr("enchant.applied", result.getHoverName(), names), true);
        } else if (System.nanoTime() >= pending.expiresAt()) {
            pending = null;
            SpeechEngine.getInstance().speak(tr("enchant.unconfirmed"), true);
        }
    }

    private static String tr(String key, Object... args) {
        return Component.translatable("mcaccessibility." + key, args).getString();
    }
}
