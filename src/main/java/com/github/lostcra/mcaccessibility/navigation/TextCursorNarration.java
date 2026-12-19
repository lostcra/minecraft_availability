package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import com.github.lostcra.mcaccessibility.tts.SpeechTextProcessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.lang.ref.WeakReference;

public final class TextCursorNarration {
    private static WeakReference<Screen> lastScreen = new WeakReference<>(null);
    private static long lastSpokenAt;
    private String previousText;
    private int previousCursor;

    public void capture(String text, int cursor) {
        previousText = text;
        previousCursor = cursor;
    }

    public void changed(String text, int cursor, KeyEvent key) {
        if (!enabled() || previousText == null) return;
        if (!text.equals(previousText)) {
            int start = 0;
            int oldEnd = previousText.length();
            int newEnd = text.length();
            while (start < oldEnd && start < newEnd && previousText.charAt(start) == text.charAt(start)) start++;
            while (oldEnd > start && newEnd > start && previousText.charAt(oldEnd - 1) == text.charAt(newEnd - 1)) {
                oldEnd--;
                newEnd--;
            }
            if (start < newEnd) speak(part(text.substring(start, newEnd)));
            else speak(tr("deleted", part(previousText.substring(start, oldEnd))));
        } else if (previousCursor != cursor) {
            speak(part(text.substring(Math.min(previousCursor, cursor), Math.max(previousCursor, cursor))));
        } else if (key != null && key.isLeft()) {
            speak(tr("start"));
        } else if (key != null && key.isRight()) {
            speak(tr("end"));
        }
    }

    public static boolean readShortcut(KeyEvent event) {
        return enabled() && event.hasControlDown() && !event.hasAltDown()
                && (event.key() == InputConstants.KEY_R || event.keycode() == InputConstants.KEYCODE_R);
    }

    public static void readLine(int line, String text, int column) {
        if (enabled()) speak(tr("line", line + 1, content(text), column));
    }

    public static void readSignLine(int line, String text, int cursor) {
        if (enabled()) speak(tr("sign_line", line + 1, content(text), text.codePointCount(0, cursor)));
    }

    public static String content(String value) {
        return value.isBlank() ? tr("empty") : value;
    }

    private static String part(String value) {
        if (value.equals("\n")) return tr("new_line");
        if (value.length() == 1) {
            return SpeechTextProcessor.narrateCharacter(value.charAt(0), AccessibilityConfig.get().getCapitalMode());
        }
        return value;
    }

    public static boolean enabled() {
        AccessibilityConfig config = AccessibilityConfig.get();
        return config.isMasterEnabled() && config.isScreenNarrationEnabled();
    }

    public static void speak(String text) {
        lastScreen = new WeakReference<>(Minecraft.getInstance().gui.screen());
        lastSpokenAt = System.currentTimeMillis();
        SpeechEngine.getInstance().speak(text, true);
    }

    public static boolean recentlySpoke() {
        Screen screen = lastScreen.get();
        return screen != null && screen == Minecraft.getInstance().gui.screen()
                && System.currentTimeMillis() - lastSpokenAt < 400L;
    }

    private static String tr(String key, Object... args) {
        return Component.translatable("mcaccessibility.text_editor." + key, args).getString();
    }
}
