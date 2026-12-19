package com.github.lostcra.mcaccessibility.integration;

import com.github.lostcra.mcaccessibility.MinecraftAvailabilityMod;
import com.github.lostcra.mcaccessibility.api.AccessibilityAddon;
import com.github.lostcra.mcaccessibility.api.AccessibilityApi;
import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.api.ScreenLabel;
import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.navigation.ScreenTextHelper;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public final class AccessibilityAddons {
    private static final String ENTRYPOINT = "mcaccessibility:accessibility_v1";
    private static List<ScreenProvider<?, String>> screenNarrations = List.of();
    private static Map<Item, List<AddonProvider<ItemStack, String>>> itemNarrations = Map.of();

    private AccessibilityAddons() {}

    public static void initialize() {
        List<ScreenProvider<?, String>> screens = new ArrayList<>();
        List<ScreenProvider<?, List<ScreenLabel>>> labels = new ArrayList<>();
        Map<Item, List<AddonProvider<ItemStack, String>>> items = new HashMap<>();
        for (EntrypointContainer<AccessibilityAddon> entry : FabricLoader.getInstance()
                .getEntrypointContainers(ENTRYPOINT, AccessibilityAddon.class)) {
            String modId = entry.getProvider().getMetadata().getId();
            AddonApi api = new AddonApi(modId);
            try {
                entry.getEntrypoint().initialize(api);
                screens.addAll(api.screens);
                labels.addAll(api.labels);
                api.items.forEach((item, providers) ->
                        items.computeIfAbsent(item, unused -> new ArrayList<>()).addAll(providers));
            } catch (RuntimeException | LinkageError error) {
                MinecraftAvailabilityMod.LOGGER.error("Could not initialize accessibility add-on {}", modId, error);
            } finally {
                api.registering = false;
                api.screens.clear();
                api.labels.clear();
                api.items.clear();
            }
        }
        screenNarrations = List.copyOf(screens);
        itemNarrations = Map.copyOf(items);
        if (!labels.isEmpty()) {
            List<ScreenProvider<?, List<ScreenLabel>>> providers = List.copyOf(labels);
            ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
                if (providers.stream().anyMatch(provider -> provider.matches(screen))) {
                    ScreenTextHelper.clearAddonScreenLabels(screen);
                }
            });
            ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
                for (ScreenProvider<?, List<ScreenLabel>> provider : providers) {
                    List<ScreenLabel> result = provider.get(screen);
                    if (result != null) {
                        for (ScreenLabel label : result) {
                            ScreenTextHelper.addAddonScreenLabel(screen, label);
                        }
                    }
                }
            });
        }
    }

    public static List<String> collectScreenNarration(Screen screen) {
        if (screenNarrations.isEmpty()) {
            return List.of();
        }
        List<String> text = new ArrayList<>();
        for (ScreenProvider<?, String> narration : screenNarrations) {
            String result = narration.get(screen);
            if (result != null) {
                text.add(result);
            }
        }
        return text;
    }

    public static List<String> collectItemNarration(ItemStack stack) {
        List<AddonProvider<ItemStack, String>> providers = itemNarrations.get(stack.getItem());
        if (providers == null) {
            return List.of();
        }
        List<String> text = new ArrayList<>();
        for (AddonProvider<ItemStack, String> provider : providers) {
            String result = provider.get(stack.copy());
            if (result != null) {
                text.add(result);
            }
        }
        return text;
    }

    private static final class AddonApi implements AccessibilityApi {
        private final String modId;
        private final List<ScreenProvider<?, String>> screens = new ArrayList<>();
        private final List<ScreenProvider<?, List<ScreenLabel>>> labels = new ArrayList<>();
        private final Map<Item, List<AddonProvider<ItemStack, String>>> items = new HashMap<>();
        private boolean registering = true;

        private AddonApi(String modId) {
            this.modId = modId;
        }

        @Override
        public boolean isNarrationEnabled() {
            return AccessibilityConfig.get().isMasterEnabled();
        }

        @Override
        public boolean isNarrationEnabled(NarrationFeature feature) {
            Objects.requireNonNull(feature, "feature");
            AccessibilityConfig config = AccessibilityConfig.get();
            return config.isMasterEnabled() && switch (feature) {
                case CHAT -> config.isChatNarrationEnabled();
                case SCREEN -> config.isScreenNarrationEnabled();
                case INVENTORY -> config.isInventoryNarrationEnabled();
                case ADVANCEMENTS -> config.isAdvancementNarrationEnabled();
                case ITEM_DETAILS -> config.isInventoryNarrationEnabled() && config.isDetailedTooltips();
            };
        }

        @Override
        public void narrate(Component text, boolean interrupt) {
            Objects.requireNonNull(text, "text");
            if (isNarrationEnabled()) {
                SpeechEngine.getInstance().speak(text.getString(), interrupt);
            }
        }

        @Override
        public void stopNarration() {
            SpeechEngine.getInstance().stop();
        }

        @Override
        public boolean readCurrentScreen() {
            return ScreenTextHelper.requestReadCurrentScreen(Minecraft.getInstance());
        }

        @Override
        public void addFocusableText(Screen screen, int x, int y, int width, int height, Component text) {
            ScreenTextHelper.addFocusableText(Objects.requireNonNull(screen, "screen"),
                    x, y, width, height, Objects.requireNonNull(text, "text"));
        }

        @Override
        public <S extends Screen> void registerScreenNarration(Class<S> screenType, Function<S, Component> provider) {
            requireRegistration();
            Objects.requireNonNull(screenType, "screenType");
            Objects.requireNonNull(provider, "provider");
            screens.add(new ScreenProvider<>(screenType, new AddonProvider<>(modId, screenType.getName(),
                    screen -> narrationText(provider.apply(screen)))));
        }

        @Override
        public <S extends Screen> void registerScreenLabels(Class<S> screenType, Function<S, List<ScreenLabel>> provider) {
            requireRegistration();
            Objects.requireNonNull(screenType, "screenType");
            Objects.requireNonNull(provider, "provider");
            labels.add(new ScreenProvider<>(screenType, new AddonProvider<>(modId, screenType.getName() + " labels",
                    screen -> List.copyOf(provider.apply(screen)))));
        }

        @Override
        public void registerItemNarration(Item item, Function<ItemStack, Component> provider) {
            requireRegistration();
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(provider, "provider");
            items.computeIfAbsent(item, unused -> new ArrayList<>())
                    .add(new AddonProvider<>(modId, item.toString(), stack -> narrationText(provider.apply(stack))));
        }

        private void requireRegistration() {
            if (!registering) {
                throw new IllegalStateException("Providers must be registered during add-on initialization");
            }
        }
    }

    private static String narrationText(Component component) {
        return component == null ? null : component.getString().trim();
    }

    private record ScreenProvider<S extends Screen, R>(Class<S> screenType, AddonProvider<S, R> provider) {
        private boolean matches(Screen screen) {
            return screenType.isInstance(screen);
        }

        private R get(Screen screen) {
            return matches(screen) ? provider.get(screenType.cast(screen)) : null;
        }
    }

    private static final class AddonProvider<T, R> {
        private final String modId;
        private final String description;
        private final Function<T, R> provider;
        private boolean failed;

        private AddonProvider(String modId, String description, Function<T, R> provider) {
            this.modId = modId;
            this.description = description;
            this.provider = provider;
        }

        private R get(T value) {
            if (failed) {
                return null;
            }
            try {
                return provider.apply(value);
            } catch (RuntimeException | LinkageError error) {
                failed = true;
                MinecraftAvailabilityMod.LOGGER.error("Disabled accessibility provider from {} for {}",
                        modId, description, error);
                return null;
            }
        }
    }
}
