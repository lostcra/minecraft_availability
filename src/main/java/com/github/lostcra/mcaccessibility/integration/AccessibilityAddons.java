package com.github.lostcra.mcaccessibility.integration;

import com.github.lostcra.mcaccessibility.MinecraftAvailabilityMod;
import com.github.lostcra.mcaccessibility.api.AccessibilityAddon;
import com.github.lostcra.mcaccessibility.api.AccessibilityApi;
import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public final class AccessibilityAddons {
    private static final String ENTRYPOINT = "mcaccessibility:accessibility_v1";
    private static List<ScreenNarration<?>> narrations = List.of();

    private AccessibilityAddons() {}

    public static void initialize() {
        List<ScreenNarration<?>> registered = new ArrayList<>();
        for (EntrypointContainer<AccessibilityAddon> entry : FabricLoader.getInstance()
                .getEntrypointContainers(ENTRYPOINT, AccessibilityAddon.class)) {
            String modId = entry.getProvider().getMetadata().getId();
            AddonApi api = new AddonApi(modId);
            try {
                entry.getEntrypoint().initialize(api);
                registered.addAll(api.registrations);
            } catch (RuntimeException | LinkageError error) {
                MinecraftAvailabilityMod.LOGGER.error("Could not initialize accessibility add-on {}", modId, error);
            } finally {
                api.registrations = null;
            }
        }
        narrations = List.copyOf(registered);
    }

    public static List<String> collectScreenNarration(Screen screen) {
        if (narrations.isEmpty()) {
            return List.of();
        }
        List<String> text = new ArrayList<>();
        for (ScreenNarration<?> narration : narrations) {
            narration.collect(screen, text);
        }
        return text;
    }

    private static final class AddonApi implements AccessibilityApi {
        private final String modId;
        private List<ScreenNarration<?>> registrations = new ArrayList<>();

        private AddonApi(String modId) {
            this.modId = modId;
        }

        @Override
        public boolean isNarrationEnabled() {
            return AccessibilityConfig.get().isMasterEnabled();
        }

        @Override
        public void narrate(Component text, boolean interrupt) {
            Objects.requireNonNull(text, "text");
            if (isNarrationEnabled()) {
                SpeechEngine.getInstance().speak(text.getString(), interrupt);
            }
        }

        @Override
        public <S extends Screen> void registerScreenNarration(Class<S> screenType, Function<S, Component> provider) {
            if (registrations == null) {
                throw new IllegalStateException("Screen narration must be registered during add-on initialization");
            }
            registrations.add(new ScreenNarration<>(modId, Objects.requireNonNull(screenType, "screenType"),
                    Objects.requireNonNull(provider, "provider")));
        }
    }

    private static final class ScreenNarration<S extends Screen> {
        private final String modId;
        private final Class<S> screenType;
        private final Function<S, Component> provider;
        private boolean failed;

        private ScreenNarration(String modId, Class<S> screenType, Function<S, Component> provider) {
            this.modId = modId;
            this.screenType = screenType;
            this.provider = provider;
        }

        private void collect(Screen screen, List<String> text) {
            if (failed || !screenType.isInstance(screen)) {
                return;
            }
            try {
                Component result = provider.apply(screenType.cast(screen));
                if (result != null) {
                    text.add(result.getString());
                }
            } catch (RuntimeException | LinkageError error) {
                failed = true;
                MinecraftAvailabilityMod.LOGGER.error("Disabled screen narration provider from {} for {}",
                        modId, screenType.getName(), error);
            }
        }
    }
}
