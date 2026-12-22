package com.github.lostcra.mcaccessibility.forge;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.config.CustomSynthesizerConfig;
import java.lang.reflect.Field;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import com.github.lostcra.mcaccessibility.tts.CustomCommandBackend;
import com.github.lostcra.mcaccessibility.tts.SpeechBackend;
import com.github.lostcra.mcaccessibility.tts.SpeechTextProcessor;
import com.github.lostcra.mcaccessibility.tts.WindowsSapiBackend;
import com.mojang.text2speech.Narrator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.chat.NarratorChatListener;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.ITextProperties;

public final class ForgeSpeech {
    private static final SpeechBackend MOJANG = new VanillaBackend();
    private static final WindowsSapiBackend SAPI = new WindowsSapiBackend(MOJANG);
    private static final List<SpeechBackend> CUSTOM = new ArrayList<>();

    private ForgeSpeech() {
    }

    public static boolean enabled() {
        return AccessibilityConfig.get().isMasterEnabled();
    }

    public static boolean inventoryEnabled() {
        AccessibilityConfig config = AccessibilityConfig.get();
        return config.isMasterEnabled() && config.isInventoryNarrationEnabled() && config.isKeyboardInventoryNav();
    }

    public static boolean screenNarrationEnabled() {
        return enabled() && config().isScreenNarrationEnabled();
    }

    public static void speak(String text) {
        say(text, true);
    }

    public static void say(String text, boolean interrupt) {
        if (enabled()) deliver(text, interrupt);
    }

    static AccessibilityConfig config() { return AccessibilityConfig.get(); }

    public static String item(ItemStack stack) {
        return item(stack, config().isDetailedTooltips() && !stack.isEmpty()
                ? stack.getTooltipLines(Minecraft.getInstance().player, ITooltipFlag.TooltipFlags.NORMAL)
                : Collections.emptyList());
    }

    static String item(ItemStack stack, List<? extends ITextProperties> tooltip) {
        if (stack.isEmpty()) return tr("empty");
        Set<String> lines = new LinkedHashSet<>();
        add(lines, stack.getHoverName().getString());
        if (stack.getCount() > 1) add(lines, tr("item.count", stack.getCount()));
        if (config().isDetailedTooltips()) {
            tooltip.forEach(line -> add(lines, line.getString()));
            ForgeAccessibility.appendItemText(stack, lines);
        }
        return sentences(lines);
    }

    static void add(Set<String> lines, String text) {
        if (text != null && !text.trim().isEmpty()) lines.add(text.trim());
    }

    static String sentences(Iterable<String> lines) {
        StringBuilder text = new StringBuilder();
        for (String line : lines) {
            if (line.isEmpty()) continue;
            if (text.length() > 0) {
                if (".!?".indexOf(text.charAt(text.length() - 1)) < 0) text.append('.');
                text.append(' ');
            }
            text.append(line);
        }
        return text.toString();
    }

    static String tr(String key, Object... args) {
        return I18n.get("mcaccessibility.forge." + key, args);
    }

    public static void toggle() {
        AccessibilityConfig config = AccessibilityConfig.get();
        config.setMasterEnabled(!enabled());
        config.save();
        if (!enabled()) stop();
        deliver(I18n.get(enabled() ? "mcaccessibility.status.voiceover_on" : "mcaccessibility.status.voiceover_off"), true);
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
        deliver(I18n.get("mcaccessibility.status.test_voice", backend().getName()), true);
    }

    private static void deliver(String text, boolean interrupt) {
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
            return NarratorHolder.INSTANCE;
        }

        private static final class NarratorHolder {
            private static final Narrator INSTANCE = findNarrator();

            private static Narrator findNarrator() {
                for (Field field : NarratorChatListener.class.getDeclaredFields()) {
                    if (field.getType() != Narrator.class) continue;
                    try {
                        field.setAccessible(true);
                        return (Narrator) field.get(NarratorChatListener.INSTANCE);
                    } catch (IllegalAccessException error) {
                        throw new IllegalStateException(error);
                    }
                }
                return Narrator.getNarrator();
            }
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
