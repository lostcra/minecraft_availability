package com.github.lostcra.mcaccessibility.api;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Function;

/**
 * Client-thread API provided to an {@link AccessibilityAddon}. An add-on may keep
 * this instance to make announcements later, for example from a key binding.
 */
public interface AccessibilityApi {
    /** Returns the current master voiceover setting. */
    boolean isNarrationEnabled();

    /**
     * Speaks localized text using the player's speech settings when voiceover is
     * enabled. Pass {@code true} to interrupt current speech. Passing {@code false}
     * requests non-interrupting playback, subject to the selected synthesizer.
     */
    void narrate(Component text, boolean interrupt);

    /**
     * Adds supplementary text for instances of {@code screenType}, including subclasses.
     * Register only during {@link AccessibilityAddon#initialize}. The provider is invoked
     * when screen narration or the read-current-screen shortcut collects text. It may be
     * called repeatedly and should be fast and have no side effects. Return {@code null}
     * when there is no text to contribute.
     */
    <S extends Screen> void registerScreenNarration(Class<S> screenType, Function<S, Component> provider);
}
