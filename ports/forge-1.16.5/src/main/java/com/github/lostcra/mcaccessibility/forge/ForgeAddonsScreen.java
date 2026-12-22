package com.github.lostcra.mcaccessibility.forge;

import com.github.lostcra.mcaccessibility.addons.AddonInstaller;
import com.mojang.blaze3d.matrix.MatrixStack;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

final class ForgeAddonsScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget source;
    private Button pixelmon;
    private Button jei;
    private Button install;
    private boolean busy;
    private ITextComponent status = text("addons.forge_note");
    private String sourceValue = "";

    ForgeAddonsScreen(Screen parent) {
        super(text("addons.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int width = Math.min(310, this.width - 16);
        int left = (this.width - width) / 2;
        pixelmon = addButton(new Button(left, 34, width, 20, text("addons.pixelmon"), button -> install(AddonInstaller.PIXELMON_URL, false)));
        jei = addButton(new Button(left, 58, width, 20, text("addons.jei"), button -> install("", true)));
        source = new TextFieldWidget(font, left, 82, width, 20, text("addons.source"));
        source.setMaxLength(2048);
        source.setValue(sourceValue);
        source.setResponder(value -> sourceValue = value);
        children.add(source);
        install = addButton(new Button(left, 106, width, 20, text("addons.install"), button -> install(sourceValue, false)));
        addButton(new Button(left, height - 27, width, 20, new TranslationTextComponent("gui.done"), button -> onClose()));
        pixelmon.active = jei.active = !busy;
        install.active = !busy;
    }

    private void install(String value, boolean downloadJei) {
        if (busy) return;
        if (!downloadJei && value.trim().isEmpty()) {
            status(text("addons.source"));
            return;
        }
        busy = true;
        pixelmon.active = jei.active = false;
        install.active = false;
        status(text("addons.installing"));
        Path game = minecraft.gameDirectory.toPath();
        CompletableFuture.supplyAsync(() -> {
            try {
                return downloadJei ? AddonInstaller.installJei(game, AddonInstaller.Loader.FORGE)
                        : AddonInstaller.install(game, AddonInstaller.Loader.FORGE, value);
            } catch (IOException | RuntimeException error) {
                throw new CompletionException(error);
            }
        }).whenComplete((file, error) -> minecraft.execute(() -> {
            busy = false;
            pixelmon.active = jei.active = true;
            install.active = true;
            status(error == null ? text("addons.installed", file) : text("addons.failed", error.getCause().getMessage()));
        }));
    }

    private void status(ITextComponent message) {
        status = message;
        if (minecraft.screen == this) ForgeSpeech.say(message.getString(), true);
    }

    @Override
    public void render(MatrixStack pose, int mouseX, int mouseY, float delta) {
        renderBackground(pose);
        drawCenteredString(pose, font, title, width / 2, 12, 0xFFFFFF);
        font.drawWordWrap(status, 8, 130, width - 16, 0xFFFFFF);
        source.render(pose, mouseX, mouseY, delta);
        super.render(pose, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private static ITextComponent text(String key, Object... args) {
        return new TranslationTextComponent("mcaccessibility." + key, args);
    }
}
