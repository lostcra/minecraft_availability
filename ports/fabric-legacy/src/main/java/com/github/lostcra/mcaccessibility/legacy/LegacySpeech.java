package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.legacy.mixin.NarratorAccessor;
import com.github.lostcra.mcaccessibility.tts.SpeechTextProcessor;
import com.mojang.text2speech.Narrator;
import net.minecraft.client.gui.chat.NarratorChatListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.inventory.Slot;

public final class LegacySpeech {
    private static boolean enabled = true;
    private static boolean chat = true;

    private LegacySpeech() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean inventoryEnabled() {
        return enabled;
    }

    public static void screen(Screen screen) {
        speak(screen.getTitle().getString());
    }

    public static String slotDetails(Slot slot) {
        return "";
    }

    public static boolean handleInventoryKey(Screen screen, int key) {
        return false;
    }

    public static void speak(String text) {
        if (enabled) say(text);
    }

    public static void chat(String text) {
        if (chat) speak(text);
    }

    public static void toggle() {
        enabled = !enabled;
        say(I18n.get(enabled ? "mcaccessibility.status.voiceover_on" : "mcaccessibility.status.voiceover_off"));
    }

    public static void toggleChat() {
        chat = !chat;
        speak(I18n.get(chat ? "mcaccessibility.status.chat_on" : "mcaccessibility.status.chat_off"));
    }

    private static void say(String text) {
        if (text.trim().isEmpty()) return;
        Narrator narrator = ((NarratorAccessor) NarratorChatListener.INSTANCE).mcaccess$getNarrator();
        if (narrator.active()) narrator.say(SpeechTextProcessor.translateEmojis(text), true);
    }
}
