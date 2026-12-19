package com.github.lostcra.mcaccessibility.api;

import net.minecraft.network.chat.Component;

import java.util.Objects;

/** A keyboard-focusable description of an existing label, in GUI coordinates. */
public record ScreenLabel(int x, int y, int width, int height, Component text) {
    public ScreenLabel {
        Objects.requireNonNull(text, "text");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Screen label bounds must have positive width and height");
        }
    }
}
