package com.github.lostcra.mcaccessibility.api;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Function;

/**
 * Client-thread API provided to an {@link AccessibilityAddon}. An add-on may keep
 * this instance to make announcements later, for example from a key binding.
 */
public interface AccessibilityApi {
    /** Returns the current master voiceover setting. */
    boolean isNarrationEnabled();

    /** Returns whether the master switch and this feature's settings are enabled. */
    boolean isNarrationEnabled(NarrationFeature feature);

    /**
     * Speaks localized text using the player's speech settings when voiceover is
     * enabled. Pass {@code true} to interrupt current speech. Passing {@code false}
     * requests non-interrupting playback, subject to the selected synthesizer.
     */
    void narrate(Component text, boolean interrupt);

    /** Speaks only when the given feature is enabled. */
    default void narrate(NarrationFeature feature, Component text, boolean interrupt) {
        if (isNarrationEnabled(feature)) {
            narrate(text, interrupt);
        }
    }

    /** Stops shared speech playback, including speech started by the mod or other add-ons. */
    void stopNarration();

    /**
     * Schedules the same text readout as Ctrl+Alt+R for the current screen.
     * Returns false if voiceover is disabled or no screen is open.
     */
    boolean readCurrentScreen();

    /**
     * Adds a keyboard-focusable narration stop for text drawn by the screen itself.
     * Call once per label during the screen's initialization, including after resize.
     * The bounds are screen coordinates. Focus is available when screen narration is enabled.
     */
    void addFocusableText(Screen screen, int x, int y, int width, int height, Component text);

    /**
     * Adds supplementary text for instances of {@code screenType}, including subclasses.
     * Register only during {@link AccessibilityAddon#initialize}. The provider is invoked
     * when screen narration or the read-current-screen shortcut collects text. It may be
     * called repeatedly and should be fast and have no side effects. Return {@code null}
     * when there is no text to contribute.
     */
    <S extends Screen> void registerScreenNarration(Class<S> screenType, Function<S, Component> provider);

    /**
     * Supplies keyboard-focusable labels for matching screens, including subclasses.
     * Register during {@link AccessibilityAddon#initialize}. The provider is called
     * after the screen is initialized or resized, so coordinates can use its current
     * layout. Return an empty list when there are no labels. The mod replaces the
     * previous labels from these providers whenever the layout is collected again.
     */
    <S extends Screen> void registerScreenLabels(Class<S> screenType, Function<S, List<ScreenLabel>> provider);

    /**
     * Adds supplementary text for stacks of the given item during detailed inventory
     * slot narration. Register only during {@link AccessibilityAddon#initialize}.
     * The provider receives a copy of the stack and may return {@code null}.
     */
    void registerItemNarration(Item item, Function<ItemStack, Component> provider);
}
