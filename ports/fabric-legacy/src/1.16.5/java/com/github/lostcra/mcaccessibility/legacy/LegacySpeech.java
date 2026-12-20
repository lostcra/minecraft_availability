package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.config.CustomSynthesizerConfig;
import com.github.lostcra.mcaccessibility.legacy.mixin.NarratorAccessor;
import com.github.lostcra.mcaccessibility.tts.CustomCommandBackend;
import com.github.lostcra.mcaccessibility.tts.SpeechBackend;
import com.github.lostcra.mcaccessibility.tts.SpeechTextProcessor;
import com.github.lostcra.mcaccessibility.tts.WindowsSapiBackend;
import com.mojang.text2speech.Narrator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.chat.NarratorChatListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.inventory.Slot;

public final class LegacySpeech {
    private static final SpeechBackend MOJANG = new VanillaBackend();
    private static final WindowsSapiBackend SAPI = new WindowsSapiBackend(MOJANG);
    private static final List<SpeechBackend> CUSTOM = new ArrayList<>();

    private LegacySpeech() {
    }

    public static boolean isEnabled() {
        return AccessibilityConfig.get().isMasterEnabled();
    }

    public static boolean inventoryEnabled() {
        AccessibilityConfig config = AccessibilityConfig.get();
        return config.isMasterEnabled() && config.isInventoryNarrationEnabled() && config.isKeyboardInventoryNav();
    }

    public static void speak(String text) {
        speak(text, true);
    }

    public static void speak(String text, boolean interrupt) {
        if (isEnabled()) say(text, interrupt);
    }

    public static void screen(Screen screen) {
        if (isEnabled() && AccessibilityConfig.get().isScreenNarrationEnabled()) {
            LegacyAccessibility.narrateScreen(screen, false);
        }
    }

    public static String slotDetails(Slot slot) {
        return LegacyAccessibility.slotDetails(slot);
    }

    public static boolean handleInventoryKey(Screen screen, int key) {
        return LegacyRecipeNavigation.key(screen, key);
    }

    public static void chat(String text) {
        if (AccessibilityConfig.get().isChatNarrationEnabled()) {
            speak(text, false);
        }
    }

    public static void toggle() {
        AccessibilityConfig config = AccessibilityConfig.get();
        config.setMasterEnabled(!isEnabled());
        config.save();
        if (!isEnabled()) stop();
        say(I18n.get(isEnabled() ? "mcaccessibility.status.voiceover_on" : "mcaccessibility.status.voiceover_off"), true);
    }

    public static void toggleChat() {
        AccessibilityConfig config = AccessibilityConfig.get();
        config.setChatNarrationEnabled(!config.isChatNarrationEnabled());
        config.save();
        speak(I18n.get(config.isChatNarrationEnabled() ? "mcaccessibility.status.chat_on" : "mcaccessibility.status.chat_off"));
    }

    public static void reloadCustom() {
        CUSTOM.forEach(SpeechBackend::stop);
        CUSTOM.clear();
        for (CustomSynthesizerConfig config : AccessibilityConfig.get().getCustomSynthesizers()) {
            if (config != null && config.getId() != null) CUSTOM.add(new CustomCommandBackend(config));
        }
    }

    public static List<SpeechBackend> availableBackends() {
        List<SpeechBackend> backends = new ArrayList<>();
        if (SAPI.isAvailable()) backends.add(SAPI);
        for (SpeechBackend backend : CUSTOM) {
            if (backend.isAvailable()) backends.add(backend);
        }
        backends.add(MOJANG);
        return backends;
    }

    public static SpeechBackend backend() {
        String selection = AccessibilityConfig.get().getTtsEngine();
        for (SpeechBackend backend : availableBackends()) {
            if (backend.getId().equalsIgnoreCase(selection)) return backend;
        }
        return SAPI.isAvailable() ? SAPI : MOJANG;
    }

    public static void stop() {
        CUSTOM.forEach(SpeechBackend::stop);
        SAPI.stop();
    }

    public static void test() {
        say(I18n.get("mcaccessibility.status.test_voice", backend().getName()), true);
    }

    private static void say(String text, boolean interrupt) {
        if (text == null || text.trim().isEmpty()) return;
        AccessibilityConfig config = AccessibilityConfig.get();
        String processed = config.isReadEmojis() ? SpeechTextProcessor.translateEmojis(text) : text;
        SpeechBackend backend = backend();
        if (!(backend instanceof CustomCommandBackend) || !((CustomCommandBackend) backend).isEspeak()) {
            processed = SpeechTextProcessor.processPunctuation(processed, config.getPunctuationMode());
        }
        backend.speak(processed, interrupt, config.getSpeechVolume(), config.getSpeechRate(), config.getSelectedVoice());
    }

    private static final class VanillaBackend implements SpeechBackend {
        private Narrator narrator() {
            return ((NarratorAccessor) NarratorChatListener.INSTANCE).mcaccess$getNarrator();
        }

        @Override public String getId() { return "MOJANG"; }
        @Override public String getName() { return "Mojang"; }
        @Override public boolean isAvailable() { return narrator().active(); }
        @Override public List<String> getAvailableVoices() { return Collections.singletonList("Default"); }
        @Override public void stop() { if (isAvailable()) narrator().clear(); }

        @Override
        public void speak(String text, boolean interrupt, int volume, int rate, String voice) {
            if (volume > 0 && isAvailable()) narrator().say(text, interrupt);
        }
    }
}
