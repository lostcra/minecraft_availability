package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.mixin.AccessorAbstractWidget;
import com.github.lostcra.mcaccessibility.mixin.AccessorBeaconPowerButton;
import com.github.lostcra.mcaccessibility.mixin.AccessorBeaconScreenButton;
import com.github.lostcra.mcaccessibility.mixin.AccessorMerchantScreen;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.LoomMenu;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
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
        return screen instanceof EnchantmentScreen || screen instanceof LoomScreen
                || screen instanceof MerchantScreen || screen instanceof BeaconScreen;
    }

    static boolean hasFocus(AbstractContainerScreen<?> screen) {
        return focused.get() == screen;
    }

    public static boolean hasWidgetFocus(AbstractContainerScreen<?> screen) {
        return hasFocus(screen) && (screen instanceof BeaconScreen || screen instanceof MerchantScreen);
    }

    static String label(AbstractContainerScreen<?> screen) {
        return tr(switch (screen) {
            case EnchantmentScreen ignored -> "enchant.options";
            case MerchantScreen ignored -> "trade.options";
            case BeaconScreen ignored -> "beacon.options";
            default -> "loom.options";
        });
    }

    static void reset() {
        focused.clear();
        pending = null;
    }

    public static void onMouseClicked(AbstractContainerScreen<?> screen) {
        if (hasFocus(screen)) leave(screen);
    }

    static void enter(AbstractContainerScreen<?> screen) {
        focused = new WeakReference<>(screen);
        selected = switch (screen) {
            case LoomScreen loom -> Math.max(0, loom.getMenu().getSelectedBannerPatternIndex());
            case MerchantScreen merchant -> ((AccessorMerchantScreen) merchant).mcaccess$getShopItem();
            default -> 0;
        };
        selected = Math.clamp(selected, 0, Math.max(0, count(screen) - 1));
        focusWidget(screen);
        speak(label(screen) + ". " + describe(screen));
    }

    private static int count(AbstractContainerScreen<?> screen) {
        return switch (screen) {
            case EnchantmentScreen enchant -> enchant.getMenu().costs.length;
            case LoomScreen loom -> hasMaxPatterns(loom.getMenu()) ? 0 : loom.getMenu().getSelectablePatterns().size();
            case MerchantScreen merchant -> merchant.getMenu().getOffers().size();
            case BeaconScreen beacon -> beaconButtons(beacon).size();
            default -> 0;
        };
    }

    public static boolean handleKey(AbstractContainerScreen<?> screen, KeyEvent event) {
        if (focused.get() != screen) return false;
        int key = event.key();
        if (key == InputConstants.KEY_ESCAPE) {
            leave(screen);
            return false;
        }
        if (event.isCycleFocus() || key == InputConstants.KEY_TAB) {
            leave(screen);
            InventoryNavigator.moveFromVirtualBlock(screen, BLOCK_ID, !event.hasShiftDown());
            return true;
        }

        int total = count(screen);
        int step = 0;
        if (event.isLeft() || event.isUp()) step = -1;
        if (event.isRight() || event.isDown()) step = 1;
        if (screen instanceof MerchantScreen) {
            if (key == InputConstants.KEY_PAGEUP) step = -7;
            if (key == InputConstants.KEY_PAGEDOWN) step = 7;
        }
        if (total > 0) {
            selected = Math.min(selected, total - 1);
            if (step != 0) {
                selected = Math.abs(step) == 1 ? Math.floorMod(selected + step, total)
                        : Math.clamp(selected + step, 0, total - 1);
                focusWidget(screen);
            }
        }

        if (event.isConfirmation() || key == InputConstants.KEY_SPACE || key == InputConstants.KEY_RETURN) {
            if (!event.hasControlDown() && !event.hasAltDown()) activate(screen, total, event);
            return true;
        }
        if (step != 0 || key == InputConstants.KEY_R || event.keycode() == InputConstants.KEYCODE_R) {
            speak(describe(screen));
            return true;
        }
        return false;
    }

    private static String describe(AbstractContainerScreen<?> screen) {
        if (screen instanceof EnchantmentScreen enchant) return describeEnchantment(enchant);
        if (screen instanceof MerchantScreen merchant) return describeTrade(merchant);
        if (screen instanceof BeaconScreen beacon) return describeBeacon(beacon);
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

    private static void leave(AbstractContainerScreen<?> screen) {
        focused.clear();
        if (screen instanceof BeaconScreen || screen instanceof MerchantScreen) screen.setFocused(null);
    }

    private static List<AbstractButton> beaconButtons(BeaconScreen screen) {
        return screen.children().stream().filter(child -> child instanceof AbstractButton button && button.visible)
                .map(child -> (AbstractButton) child)
                .sorted(Comparator.comparingInt(button -> button instanceof AccessorBeaconPowerButton power
                        ? (power.mcaccess$isPrimary() ? 0 : 1) : 2))
                .toList();
    }

    private static void focusWidget(AbstractContainerScreen<?> screen) {
        if (screen instanceof BeaconScreen beacon) {
            var buttons = beaconButtons(beacon);
            if (selected < buttons.size()) screen.setFocused(buttons.get(selected));
        } else if (screen instanceof MerchantScreen merchant && count(merchant) > 0) {
            var access = (AccessorMerchantScreen) merchant;
            List<Button> rows = screen.children().stream().filter(Button.class::isInstance)
                    .map(Button.class::cast).toList();
            if (rows.isEmpty()) return;
            int offset = Math.clamp(access.mcaccess$getScrollOff(), 0, Math.max(0, count(merchant) - rows.size()));
            if (selected < offset) offset = selected;
            if (selected >= offset + rows.size()) offset = selected - rows.size() + 1;
            access.mcaccess$setScrollOff(offset);
            screen.setFocused(rows.get(selected - offset));
        }
    }

    private static String describeTrade(MerchantScreen screen) {
        var offers = screen.getMenu().getOffers();
        if (offers.isEmpty()) return tr("trade.empty");
        var offer = offers.get(selected);
        String price = tradeStack(offer.getCostA());
        if (!offer.getCostB().isEmpty()) price = tr("trade.two_costs", price, tradeStack(offer.getCostB()));
        String stock = offer.isOutOfStock() ? tr("trade.out_of_stock")
                : tr("trade.stock", offer.getMaxUses() - offer.getUses());
        return tr("trade.offer", selected + 1, offers.size(), price, tradeStack(offer.getResult()), stock);
    }

    private static String tradeStack(ItemStack stack) {
        return tr("trade.stack", stack.getCount(), stack.getHoverName());
    }

    private static String describeBeacon(BeaconScreen screen) {
        var buttons = beaconButtons(screen);
        if (buttons.isEmpty()) return tr("beacon.options");
        AbstractButton button = buttons.get(selected);
        var access = (AccessorBeaconScreenButton) button;
        String name = ((AccessorAbstractWidget) button).mcaccess$getNarrationMessage().getString();
        if (button instanceof AccessorBeaconPowerButton power) {
            name = tr(power.mcaccess$isPrimary() ? "beacon.primary" : "beacon.secondary", name);
            if (!button.active) return name + ". " + tr("beacon.requires_tier", power.mcaccess$getTier() + 1);
        } else if (!button.active) {
            return name + ". " + tr(screen.getMenu().hasPayment() ? "beacon.requires_primary" : "beacon.requires_payment");
        }
        String state = access.mcaccess$isSelected() ? tr("beacon.selected") : CraftingNarration.availability(true);
        return name + ". " + state;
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
                    .map(holder -> EnchantmentNarration.level(holder, menu.levelClue[selected]))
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

    private static void activate(AbstractContainerScreen<?> screen, int total, KeyEvent event) {
        if (total == 0) {
            speak(describe(screen));
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || mc.player.containerMenu != screen.getMenu()) return;

        if (screen instanceof EnchantmentScreen enchant) {
            EnchantmentMenu menu = enchant.getMenu();
            if (pending != null && pending.screen().get() == enchant) return;
            if (!menu.clickMenuButton(mc.player, selected)) {
                speak(describe(screen));
                return;
            }
            mc.gameMode.handleInventoryButtonClick(menu.containerId, selected);
        } else if (screen instanceof LoomScreen loom) {
            LoomMenu menu = loom.getMenu();
            String pattern = patternName(menu, selected);
            if (menu.clickMenuButton(mc.player, selected)) {
                mc.gameMode.handleInventoryButtonClick(menu.containerId, selected);
                String message = menu.getResultSlot().hasItem() ? tr("loom.applied", pattern) : describe(screen);
                speak(message);
            }
        } else if (screen instanceof MerchantScreen merchant) {
            if (merchant.getMenu().getOffers().get(selected).isOutOfStock()) {
                speak(describeTrade(merchant));
                return;
            }
            var access = (AccessorMerchantScreen) merchant;
            access.mcaccess$setShopItem(selected);
            access.mcaccess$selectTrade();
            speak(tr("trade.selected") + ". " + describeTrade(merchant));
        } else if (screen instanceof BeaconScreen beacon) {
            AbstractButton button = beaconButtons(beacon).get(selected);
            if (button.active) button.onPress(event);
            if (mc.gui.screen() == screen) {
                selected = Math.min(selected, Math.max(0, count(screen) - 1));
                focusWidget(screen);
                speak(describeBeacon(beacon));
            }
        }
    }

    public static void beginEnchantment(int menuId) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled() || !config.isInventoryNarrationEnabled()) return;
        if (!(Minecraft.getInstance().gui.screen() instanceof EnchantmentScreen screen)
                || screen.getMenu().containerId != menuId) return;
        if (pending != null && pending.screen().get() == screen) return;
        pending = new PendingEnchantment(new WeakReference<>(screen), screen.getMenu().getSlot(0).getItem().copy(),
                System.nanoTime() + TimeUnit.SECONDS.toNanos(4));
        speak(tr("enchant.requested"));
    }

    public static void onTick(AbstractContainerScreen<?> screen) {
        if (pending == null || pending.screen().get() != screen) return;
        ItemStack result = screen.getMenu().getSlot(0).getItem();
        ItemStack before = pending.before();
        if (ItemStack.isSameItem(before, result) || before.is(Items.BOOK) && result.is(Items.ENCHANTED_BOOK)) {
            String names = EnchantmentNarration.additions(before, result);
            if (!names.isEmpty()) {
                pending = null;
                speak(tr("enchant.applied", result.getHoverName(), names));
                return;
            }
        }
        if (System.nanoTime() >= pending.expiresAt()) {
            pending = null;
            speak(tr("enchant.unconfirmed"));
        }
    }

    private static String tr(String key, Object... args) {
        return Component.translatable("mcaccessibility." + key, args).getString();
    }

    private static void speak(String text) {
        if (AccessibilityConfig.get().isInventoryNarrationEnabled()) SpeechEngine.getInstance().speak(text, true);
    }
}
