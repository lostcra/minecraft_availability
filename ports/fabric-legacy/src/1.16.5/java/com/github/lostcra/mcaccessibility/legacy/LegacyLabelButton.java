package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.api.ScreenLabel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.Button;

public final class LegacyLabelButton extends Button {
    public LegacyLabelButton(ScreenLabel label) {
        super(label.x(), label.y(), label.width(), label.height(), label.text(),
                button -> LegacySpeech.speak(button.getMessage().getString()));
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) { return false; }

    @Override
    public boolean changeFocus(boolean forward) {
        return isFocused() || LegacyAccessibility.enabled(NarrationFeature.SCREEN) ? super.changeFocus(forward) : false;
    }

    @Override
    public void renderButton(PoseStack pose, int mouseX, int mouseY, float delta) {
        if (!isFocused() || !LegacyAccessibility.enabled(NarrationFeature.SCREEN)) return;
        int right = x + width;
        int bottom = y + height;
        fill(pose, x, y, right, y + 1, -1);
        fill(pose, x, bottom - 1, right, bottom, -1);
        fill(pose, x, y, x + 1, bottom, -1);
        fill(pose, right - 1, y, right, bottom, -1);
    }
}
