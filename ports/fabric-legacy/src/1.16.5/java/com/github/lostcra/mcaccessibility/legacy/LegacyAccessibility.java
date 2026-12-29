package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.addons.AddonInstaller;
import com.github.lostcra.mcaccessibility.api.AccessibilityAddon;
import com.github.lostcra.mcaccessibility.api.AccessibilityApi;
import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.api.ScreenLabel;
import com.github.lostcra.mcaccessibility.api.port.NarrationProviders;
import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.legacy.mixin.ScreenAccess;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.apache.logging.log4j.LogManager;

public final class LegacyAccessibility implements ClientModInitializer {
    private static final NarrationProviders<Screen, Item, ItemStack, Component, ScreenLabel> PROVIDERS =
            new NarrationProviders<>(ItemStack::copy, (modId, error) ->
                    LogManager.getLogger("Minecraft Availability").error("Accessibility provider failed for " + modId, error));

    @Override
    public void onInitializeClient() {
        AccessibilityConfig.setConfigDirectory(FabricLoader.getInstance().getConfigDir().toFile());
        AccessibilityConfig.load();
        try {
            AddonInstaller.addonDirectory(FabricLoader.getInstance().getGameDir());
        } catch (java.io.IOException error) {
            LogManager.getLogger("Minecraft Availability").warn("Could not create the add-on folder", error);
        }
        LegacySpeech.reloadCustom();
        for (EntrypointContainer<AccessibilityAddon> entry : FabricLoader.getInstance()
                .getEntrypointContainers("mcaccessibility:accessibility_v1", AccessibilityAddon.class)) {
            PROVIDERS.register(entry.getProvider().getMetadata().getId(),
                    registration -> entry.getEntrypoint().initialize(new AddonApi(registration)));
        }
    }

    public static boolean enabled(NarrationFeature feature) {
        AccessibilityConfig config = AccessibilityConfig.get();
        if (!config.isMasterEnabled()) return false;
        switch (feature) {
            case CHAT: return config.isChatNarrationEnabled();
            case SCREEN: return config.isScreenNarrationEnabled();
            case INVENTORY: return config.isInventoryNarrationEnabled();
            case ADVANCEMENTS: return config.isAdvancementNarrationEnabled();
            case ITEM_DETAILS: return config.isInventoryNarrationEnabled() && config.isDetailedTooltips();
            default: throw new AssertionError(feature);
        }
    }

    public static void addRegisteredLabels(Screen screen) {
        LegacyScreenLabels target = (LegacyScreenLabels) screen;
        for (ScreenLabel label : PROVIDERS.screenLabels(screen)) target.mcaccess$addLabel(label);
    }

    public static boolean narrateScreen(Screen screen, boolean includeControls) {
        if (screen == null || !enabled(NarrationFeature.SCREEN)) return false;
        Set<String> text = new LinkedHashSet<>();
        String title = screen.getNarrationMessage().trim();
        if (!title.isEmpty()) text.add(title);
        if (screen instanceof ScreenAccess.Disconnect) addText(text, ((ScreenAccess.Disconnect) screen).mcaccess$reason());
        if (screen instanceof ScreenAccess.Error) addText(text, ((ScreenAccess.Error) screen).mcaccess$message());
        if (screen instanceof ScreenAccess.Backup) addText(text, ((ScreenAccess.Backup) screen).mcaccess$description());
        for (Component description : PROVIDERS.screenNarration(screen)) addText(text, description);
        if (includeControls) {
            for (GuiEventListener child : screen.children()) {
                if (child instanceof ContainerObjectSelectionList) {
                    for (ContainerObjectSelectionList.Entry<?> row : ((ContainerObjectSelectionList<?>) child).children()) {
                        for (GuiEventListener control : row.children()) addControl(text, control);
                    }
                } else addControl(text, child);
            }
        }
        if (text.isEmpty()) return false;
        LegacySpeech.speak(String.join(". ", text));
        return true;
    }

    public static String describe(AbstractWidget widget) {
        String narration = ((ScreenAccess.Widget) widget).mcaccess$narration().getString().trim();
        return narration.isEmpty() ? widget.getMessage().getString().trim() : narration;
    }

    private static void addControl(Set<String> text, GuiEventListener control) {
        if (!(control instanceof AbstractWidget)) return;
        AbstractWidget widget = (AbstractWidget) control;
        if (!widget.visible) return;
        String label = describe(widget);
        if (!label.isEmpty()) text.add(widget.active ? label : I18n.get("mcaccessibility.forge.minecraft.unavailable", label));
    }

    private static String lastWidget;
    private static long announcedAt;

    public static void announceWidget(String text) {
        lastWidget = text;
        announcedAt = Util.getMillis();
        LegacySpeech.speak(text);
    }

    public static void vanillaNarration(String text) {
        // Vanilla queues a second announcement after keyboard focus or activation.
        if (text.trim().equals(lastWidget) && Util.getMillis() - announcedAt < 1000) return;
        LegacySpeech.speak(text);
    }

    public static String slotDetails(Slot slot) {
        if (!slot.hasItem() || !enabled(NarrationFeature.ITEM_DETAILS)) return "";
        ItemStack stack = slot.getItem();
        Minecraft client = Minecraft.getInstance();
        TooltipFlag flag = client.options.advancedItemTooltips ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL;
        return itemDetails(stack, stack.getTooltipLines(client.player, flag));
    }

    public static String itemDetails(ItemStack stack, List<Component> tooltip) {
        if (!enabled(NarrationFeature.ITEM_DETAILS)) return "";
        Set<String> detail = new LinkedHashSet<>();
        for (int i = 1; i < tooltip.size(); i++) addText(detail, tooltip.get(i));
        for (Component description : PROVIDERS.itemNarration(stack.getItem(), stack)) addText(detail, description);
        return detail.isEmpty() ? "" : ". " + String.join(". ", detail);
    }

    private static void addText(Set<String> result, Component component) {
        String text = component.getString().trim();
        if (!text.isEmpty()) result.add(text);
    }

    private static final class AddonApi implements AccessibilityApi {
        private final NarrationProviders<Screen, Item, ItemStack, Component, ScreenLabel>.Registration providers;

        private AddonApi(NarrationProviders<Screen, Item, ItemStack, Component, ScreenLabel>.Registration providers) {
            this.providers = providers;
        }

        @Override public boolean isNarrationEnabled() { return LegacySpeech.isEnabled(); }
        @Override public boolean isNarrationEnabled(NarrationFeature feature) { return enabled(feature); }
        @Override public void stopNarration() { LegacySpeech.stop(); }
        @Override public boolean readCurrentScreen() { return narrateScreen(Minecraft.getInstance().screen, true); }

        @Override
        public void narrate(Component text, boolean interrupt) {
            LegacySpeech.speak(Objects.requireNonNull(text, "text").getString(), interrupt);
        }

        @Override
        public void addFocusableText(Screen screen, int x, int y, int width, int height, Component text) {
            ((LegacyScreenLabels) Objects.requireNonNull(screen, "screen"))
                    .mcaccess$addLabel(new ScreenLabel(x, y, width, height, text));
        }

        @Override
        public <S extends Screen> void registerScreenNarration(Class<S> screenType, Function<S, Component> provider) {
            providers.screenNarration(screenType, provider);
        }

        @Override
        public <S extends Screen> void registerScreenLabels(Class<S> screenType, Function<S, List<ScreenLabel>> provider) {
            providers.screenLabels(screenType, provider);
        }

        @Override
        public void registerItemNarration(Item item, Function<ItemStack, Component> provider) {
            providers.itemNarration(item, provider);
        }
    }
}
