package com.github.lostcra.mcaccessibility.integration;

import com.github.lostcra.mcaccessibility.MinecraftAvailabilityMod;
import com.github.lostcra.mcaccessibility.api.AccessibilityAddon;
import com.github.lostcra.mcaccessibility.api.AccessibilityApi;
import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.navigation.ScreenTextHelper;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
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
    private static List<ScreenNarration<?>> screenNarrations = List.of();
    private static Map<Item, List<NarrationProvider<ItemStack>>> itemNarrations = Map.of();

    private AccessibilityAddons() {}

    public static void initialize() {
        List<ScreenNarration<?>> screens = new ArrayList<>();
        Map<Item, List<NarrationProvider<ItemStack>>> items = new HashMap<>();
        for (EntrypointContainer<AccessibilityAddon> entry : FabricLoader.getInstance()
                .getEntrypointContainers(ENTRYPOINT, AccessibilityAddon.class)) {
            String modId = entry.getProvider().getMetadata().getId();
            AddonApi api = new AddonApi(modId);
            try {
                entry.getEntrypoint().initialize(api);
                screens.addAll(api.screens);
                api.items.forEach((item, providers) ->
                        items.computeIfAbsent(item, unused -> new ArrayList<>()).addAll(providers));
            } catch (RuntimeException | LinkageError error) {
                MinecraftAvailabilityMod.LOGGER.error("Could not initialize accessibility add-on {}", modId, error);
            } finally {
                api.registering = false;
                api.screens.clear();
                api.items.clear();
            }
        }
        screenNarrations = List.copyOf(screens);
        itemNarrations = Map.copyOf(items);
    }

    public static List<String> collectScreenNarration(Screen screen) {
        if (screenNarrations.isEmpty()) {
            return List.of();
        }
        List<String> text = new ArrayList<>();
        for (ScreenNarration<?> narration : screenNarrations) {
            narration.collect(screen, text);
        }
        return text;
    }

    public static List<String> collectItemNarration(ItemStack stack) {
        List<NarrationProvider<ItemStack>> providers = itemNarrations.get(stack.getItem());
        if (providers == null) {
            return List.of();
        }
        List<String> text = new ArrayList<>();
        for (NarrationProvider<ItemStack> provider : providers) {
            provider.collect(stack.copy(), text);
        }
        return text;
    }

    private static final class AddonApi implements AccessibilityApi {
        private final String modId;
        private final List<ScreenNarration<?>> screens = new ArrayList<>();
        private final Map<Item, List<NarrationProvider<ItemStack>>> items = new HashMap<>();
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
            screens.add(new ScreenNarration<>(screenType, new NarrationProvider<>(modId,
                    screenType.getName(), Objects.requireNonNull(provider, "provider"))));
        }

        @Override
        public void registerItemNarration(Item item, Function<ItemStack, Component> provider) {
            requireRegistration();
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(provider, "provider");
            items.computeIfAbsent(item, unused -> new ArrayList<>())
                    .add(new NarrationProvider<>(modId, item.toString(), provider));
        }

        private void requireRegistration() {
            if (!registering) {
                throw new IllegalStateException("Narration providers must be registered during add-on initialization");
            }
        }
    }

    private record ScreenNarration<S extends Screen>(Class<S> screenType, NarrationProvider<S> provider) {
        private void collect(Screen screen, List<String> text) {
            if (screenType.isInstance(screen)) {
                provider.collect(screenType.cast(screen), text);
            }
        }
    }

    private static final class NarrationProvider<T> {
        private final String modId;
        private final String description;
        private final Function<T, Component> provider;
        private boolean failed;

        private NarrationProvider(String modId, String description, Function<T, Component> provider) {
            this.modId = modId;
            this.description = description;
            this.provider = provider;
        }

        private void collect(T value, List<String> text) {
            if (failed) {
                return;
            }
            try {
                Component result = provider.apply(value);
                if (result != null) {
                    text.add(result.getString().trim());
                }
            } catch (RuntimeException | LinkageError error) {
                failed = true;
                MinecraftAvailabilityMod.LOGGER.error("Disabled narration provider from {} for {}",
                        modId, description, error);
            }
        }
    }
}
