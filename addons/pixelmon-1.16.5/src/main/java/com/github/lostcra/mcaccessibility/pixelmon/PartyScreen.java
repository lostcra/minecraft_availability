package com.github.lostcra.mcaccessibility.pixelmon;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.storage.PartyStorage;
import com.pixelmonmod.pixelmon.client.storage.ClientStorageManager;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.TranslationTextComponent;
import org.lwjgl.glfw.GLFW;

final class PartyScreen extends Screen {
    private int selected;

    PartyScreen() {
        super(new TranslationTextComponent("mcaccessibility_pixelmon.party.title"));
    }

    @Override
    protected void init() {
        PixelmonText.say(title.getString() + ". " + description(false), true);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        int direction;
        switch (key) {
            case GLFW.GLFW_KEY_UP:
            case GLFW.GLFW_KEY_LEFT: direction = -1; break;
            case GLFW.GLFW_KEY_DOWN:
            case GLFW.GLFW_KEY_RIGHT: direction = 1; break;
            case GLFW.GLFW_KEY_TAB: direction = hasShiftDown() ? -1 : 1; break;
            case GLFW.GLFW_KEY_ENTER:
            case GLFW.GLFW_KEY_KP_ENTER:
            case GLFW.GLFW_KEY_SPACE:
            case GLFW.GLFW_KEY_R:
                PixelmonText.say(description(true), true);
                return true;
            default:
                return super.keyPressed(key, scanCode, modifiers);
        }
        selected = Math.floorMod(selected + direction, PartyStorage.MAX_PARTY);
        PixelmonText.say(description(false), true);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(MatrixStack pose, int mouseX, int mouseY, float delta) {
        renderBackground(pose);
        drawCenteredString(pose, font, title, width / 2, 18, 0xFFFFFF);
        for (int i = 0; i < PartyStorage.MAX_PARTY; i++) {
            String text = PixelmonText.tr("party.slot", i + 1, PixelmonText.pokemon(pokemon(i), false));
            String line = font.plainSubstrByWidth(text, width - 36);
            drawString(pose, font, (i == selected ? "> " : "  ") + line, 12, 38 + i * 15,
                    i == selected ? 0xFFFF99 : 0xFFFFFF);
        }
    }

    private String description(boolean details) {
        if (ClientStorageManager.party == null) return PixelmonText.tr("party.unavailable");
        return PixelmonText.tr("party.slot", selected + 1, PixelmonText.pokemon(pokemon(selected), details));
    }

    private Pokemon pokemon(int slot) {
        return ClientStorageManager.party == null ? null : ClientStorageManager.party.get(slot);
    }
}
