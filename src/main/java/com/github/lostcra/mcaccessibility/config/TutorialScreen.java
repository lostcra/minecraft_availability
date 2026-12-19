package com.github.lostcra.mcaccessibility.config;

import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FittingMultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;

public class TutorialScreen extends Screen {
    private static final List<String> PLAYER_CHAPTERS = List.of(
            "start", "inventory", "workstations", "recipes", "screens", "notifications", "speech");
    private static final List<String> DEVELOPER_CHAPTERS = List.of("purpose", "setup", "hooks");

    private final Screen parent;
    private final List<String> chapters;
    private final String chapterPrefix;
    private int currentChapter;
    private boolean readOnTick = true;

    public TutorialScreen(Screen parent) {
        this(parent, false);
    }

    public TutorialScreen(Screen parent, boolean developerGuide) {
        super(Component.translatable(developerGuide ? "mcaccessibility.tutorial.addons.title" : "mcaccessibility.tutorial.title"));
        this.parent = parent;
        this.chapters = developerGuide ? DEVELOPER_CHAPTERS : PLAYER_CHAPTERS;
        this.chapterPrefix = developerGuide ? "mcaccessibility.tutorial.addons." : "mcaccessibility.tutorial.player.";
    }

    @Override
    protected void init() {
        int contentWidth = Math.min(310, this.width - 12);
        int left = (this.width - contentWidth) / 2;
        int footer = this.height - 26;
        int buttonWidth = (contentWidth - 12) / 4;

        addRenderableOnly(new StringWidget(left, 6, contentWidth, 14, getTitle(), this.font));
        addRenderableOnly(new StringWidget(left, 23, contentWidth, 14,
                Component.translatable("mcaccessibility.tutorial.chapter", currentChapter + 1,
                        chapters.size(), chapterTitle()), this.font));

        Button previous = addRenderableWidget(Button.builder(Component.translatable("mcaccessibility.tutorial.prev"),
                button -> changeChapter(-1)).bounds(left, footer, buttonWidth, 20).build());
        previous.active = currentChapter > 0;
        addRenderableWidget(Button.builder(Component.translatable("mcaccessibility.tutorial.speak_again"),
                button -> speakCurrentChapter()).bounds(left + buttonWidth + 4, footer, buttonWidth, 20).build());
        Button next = addRenderableWidget(Button.builder(Component.translatable("mcaccessibility.tutorial.next"),
                button -> changeChapter(1)).bounds(left + 2 * (buttonWidth + 4), footer, buttonWidth, 20).build());
        next.active = currentChapter + 1 < chapters.size();
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, button -> onClose())
                .bounds(left + 3 * (buttonWidth + 4), footer, buttonWidth, 20).build());

        addRenderableWidget(new FittingMultiLineTextWidget(left, 41, contentWidth, Math.max(18, footer - 46),
                chapterBody(), this.font));
    }

    private Component chapterTitle() {
        return Component.translatable(chapterPrefix + chapters.get(currentChapter) + ".title");
    }

    private Component chapterBody() {
        return Component.translatable(chapterPrefix + chapters.get(currentChapter) + ".body");
    }

    private void changeChapter(int step) {
        int next = currentChapter + step;
        if (next >= 0 && next < chapters.size()) {
            currentChapter = next;
            rebuildWidgets();
            readOnTick = true;
        }
    }

    private void speakCurrentChapter() {
        readOnTick = false;
        SpeechEngine.getInstance().speak(chapterTitle().getString() + ". " + chapterBody().getString(), true);
    }

    @Override
    public void tick() {
        if (readOnTick) speakCurrentChapter();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_PAGEUP || event.key() == InputConstants.KEY_PAGEDOWN) {
            changeChapter(event.key() == InputConstants.KEY_PAGEUP ? -1 : 1);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        SpeechEngine.getInstance().stop();
        this.minecraft.setScreenAndShow(parent);
    }
}
