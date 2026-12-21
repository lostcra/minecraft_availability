package com.github.lostcra.mcaccessibility.forge;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.AbstractGui;
import java.lang.reflect.Field;

final class ForgeUi {
    private ForgeUi() {}

    static void outline(MatrixStack pose, int x, int y, int width, int height) {
        int color = 0xFFFFFF80;
        AbstractGui.fill(pose, x - 1, y - 1, x + width + 1, y, color);
        AbstractGui.fill(pose, x - 1, y + height, x + width + 1, y + height + 1, color);
        AbstractGui.fill(pose, x - 1, y, x, y + height, color);
        AbstractGui.fill(pose, x + width, y, x + width + 1, y + height, color);
    }

    @SuppressWarnings("unchecked")
    static <T> T get(Field field, Object owner) {
        try {
            return (T) field.get(owner);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException(error);
        }
    }
}
