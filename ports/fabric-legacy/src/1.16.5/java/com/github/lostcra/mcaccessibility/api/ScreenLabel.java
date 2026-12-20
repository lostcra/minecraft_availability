package com.github.lostcra.mcaccessibility.api;

import java.util.Objects;
import net.minecraft.network.chat.Component;

/** Java 8 representation of a focusable label, in GUI coordinates. */
public final class ScreenLabel {
    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private final Component text;

    public ScreenLabel(int x, int y, int width, int height, Component text) {
        this.text = Objects.requireNonNull(text, "text");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Screen label bounds must have positive width and height");
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public int x() { return x; }
    public int y() { return y; }
    public int width() { return width; }
    public int height() { return height; }
    public Component text() { return text; }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof ScreenLabel)) return false;
        ScreenLabel label = (ScreenLabel) other;
        return x == label.x && y == label.y && width == label.width && height == label.height && text.equals(label.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, width, height, text);
    }

    @Override
    public String toString() {
        return "ScreenLabel[x=" + x + ", y=" + y + ", width=" + width + ", height=" + height + ", text=" + text + "]";
    }
}
