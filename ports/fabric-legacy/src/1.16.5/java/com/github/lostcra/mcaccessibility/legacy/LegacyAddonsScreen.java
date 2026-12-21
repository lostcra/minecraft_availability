package com.github.lostcra.mcaccessibility.legacy;

import com.github.lostcra.mcaccessibility.addons.AddonInstaller;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

final class LegacyAddonsScreen extends Screen {
    private final Screen parent;
    private EditBox source;
    private Button install;
    private boolean busy;
    private Component status = text("addons.fabric_1165");
    private String sourceValue = "";

    LegacyAddonsScreen(Screen parent) {
        super(text("addons.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int width = Math.min(310, this.width - 16);
        int left = (this.width - width) / 2;
        source = new EditBox(font, left, 62, width, 20, text("addons.source"));
        source.setMaxLength(2048);
        source.setValue(sourceValue);
        source.setResponder(value -> sourceValue = value);
        addWidget(source);
        install = addButton(new Button(left, 90, width, 20, text("addons.install"), button -> install(sourceValue)));
        addButton(new Button(left, height - 27, width, 20, new TranslatableComponent("gui.done"), button -> onClose()));
        install.active = !busy;
    }

    private void install(String value) {
        if (busy) return;
        if (value.trim().isEmpty()) {
            status(text("addons.source"));
            return;
        }
        busy = true;
        install.active = false;
        status(text("addons.installing"));
        Path game = minecraft.gameDirectory.toPath();
        CompletableFuture.supplyAsync(() -> {
            try {
                return AddonInstaller.install(game, AddonInstaller.Loader.FABRIC, value);
            } catch (IOException | RuntimeException error) {
                throw new CompletionException(error);
            }
        }).whenComplete((file, error) -> minecraft.execute(() -> {
            busy = false;
            install.active = true;
            status(error == null ? text("addons.installed", file) : text("addons.failed", error.getCause().getMessage()));
        }));
    }

    private void status(Component message) {
        status = message;
        if (minecraft.screen == this) LegacySpeech.speak(message.getString(), true);
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        renderBackground(pose);
        drawCenteredString(pose, font, title, width / 2, 12, 0xFFFFFF);
        font.drawWordWrap(status, 8, 118, width - 16, 0xFFFFFF);
        source.render(pose, mouseX, mouseY, delta);
        super.render(pose, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private static Component text(String key, Object... args) {
        return new TranslatableComponent("mcaccessibility." + key, args);
    }
}
