package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.tts.SpeechTextProcessor;
import net.minecraft.client.resources.language.I18n;
import org.lwjgl.glfw.GLFW;

public final class LegacyTextNarration {
    private LegacyTextNarration() {
    }

    public static void changed(String previous, int previousCursor, String current, int cursor, int key) {
        if (!current.equals(previous)) {
            int start = 0;
            int oldEnd = previous.length();
            int end = current.length();
            while (start < oldEnd && start < end && previous.charAt(start) == current.charAt(start)) start++;
            while (oldEnd > start && end > start && previous.charAt(oldEnd - 1) == current.charAt(end - 1)) {
                oldEnd--;
                end--;
            }
            if (start < end) LegacySpeech.speak(part(current.substring(start, end)));
            else LegacySpeech.speak(I18n.get("mcaccessibility.text_editor.deleted", part(previous.substring(start, oldEnd))));
        } else if (previousCursor != cursor && previousCursor <= current.length()) {
            int first = Math.min(previousCursor, cursor);
            int last = Math.max(previousCursor, cursor);
            LegacySpeech.speak(part(current.substring(first, last)));
        } else if (key == GLFW.GLFW_KEY_LEFT && cursor == 0) {
            LegacySpeech.speak(I18n.get("mcaccessibility.text_editor.start"));
        } else if (key == GLFW.GLFW_KEY_RIGHT && cursor == current.length()) {
            LegacySpeech.speak(I18n.get("mcaccessibility.text_editor.end"));
        }
    }

    public static void readLine(String prefix, String text, int cursor, int number, boolean sign) {
        String content = text.isEmpty() ? I18n.get("mcaccessibility.text_editor.empty") : text;
        int position = Math.max(0, Math.min(cursor, text.length()));
        String key = sign ? "mcaccessibility.text_editor.sign_line" : "mcaccessibility.text_editor.line";
        LegacySpeech.speak(prefix + I18n.get(key, number, content, text.codePointCount(0, position)));
    }

    private static String part(String text) {
        if ("\n".equals(text)) return I18n.get("mcaccessibility.text_editor.new_line");
        if (text.length() == 1) {
            return SpeechTextProcessor.narrateCharacter(text.charAt(0), AccessibilityConfig.get().getCapitalMode());
        }
        return text.trim().isEmpty() ? SpeechTextProcessor.narrateCharacter(' ', "OFF") : text.trim();
    }
}
