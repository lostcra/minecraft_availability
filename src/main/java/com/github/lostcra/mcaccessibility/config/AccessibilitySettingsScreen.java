package com.github.lostcra.mcaccessibility.config;

import com.github.lostcra.mcaccessibility.addons.AddonInstaller;
import com.github.lostcra.mcaccessibility.tts.CustomCommandBackend;
import com.github.lostcra.mcaccessibility.tts.SpeechBackend;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

public class AccessibilitySettingsScreen extends Screen {
    public static final int TAB_SYNTHESIZER = 0;
    public static final int TAB_SPEECH = 1;
    private static final int TAB_NARRATION = 2;
    private static final int TAB_ADDONS = 3;
    private static final String[] TAB_LABELS = {
            "mcaccessibility.tab.synthesizer", "mcaccessibility.tab.speech", "mcaccessibility.tab.narration",
            "mcaccessibility.addons.title"
    };

    private static int activeTab = TAB_SYNTHESIZER;

    private final Screen parent;
    private SpeechBackend currentBackend;
    private Button deleteButton;
    private boolean installingAddon;
    private String addonSource = "";
    private Component addonStatus = Component.translatable("mcaccessibility.addons.jei_note");

    public AccessibilitySettingsScreen(Screen parent) {
        super(Component.translatable("mcaccessibility.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        AccessibilityConfig config = AccessibilityConfig.get();
        this.currentBackend = SpeechEngine.getInstance().getActiveBackend(config);
        int cx = this.width / 2;
        int contentWidth = Math.min(310, this.width - 12);
        int tabWidth = (contentWidth - 12) / TAB_LABELS.length;
        int left = cx - contentWidth / 2;

        // 1. Title
        addRenderableOnly(new StringWidget(cx - 155, 6, 310, 14,
                Component.translatable("mcaccessibility.settings.title"), this.font));

        for (int i = 0; i < TAB_LABELS.length; i++) {
            int tab = i;
            String label = TAB_LABELS[i];
            Button button = addRenderableWidget(Button.builder(Component.translatable(label), btn -> selectTab(tab))
                    .bounds(left + i * (tabWidth + 4), 22, tabWidth, 18).build());
            button.setTooltip(Tooltip.create(Component.translatable(label + ".tooltip")));
            button.active = i != activeTab;
        }

        // 3. Render contents of the currently selected tab
        int contentY = 46;
        switch (activeTab) {
            case TAB_NARRATION:
                initNarrationTab(left, contentY, contentWidth, config);
                break;
            case TAB_ADDONS:
                initAddonsTab(left, contentY, contentWidth);
                break;
            case TAB_SPEECH:
                initSpeechTab(cx, contentY, config);
                break;
            case TAB_SYNTHESIZER:
            default:
                initSynthesizerTab(cx, contentY, config);
                break;
        }

        int bottomY = this.height - 26;
        tabWidth = (contentWidth - 8) / 3;
        addGuideButton(left, bottomY, tabWidth, "mcaccessibility.tab.tutorial", false);
        addGuideButton(left + tabWidth + 4, bottomY, tabWidth, "mcaccessibility.tab.addons", true);
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, btn -> onClose())
                .bounds(left + 2 * (tabWidth + 4), bottomY, tabWidth, 20).build());
    }

    private void initAddonsTab(int x, int y, int width) {
        addRenderableOnly(new StringWidget(x, y, width, 16, addonStatus, this.font));
        Button jei = addRenderableWidget(Button.builder(Component.translatable("mcaccessibility.addons.jei"),
                button -> installAddon(true)).bounds(x, y + 20, width, 20).build());
        EditBox source = addRenderableWidget(new EditBox(this.font, x, y + 44, width, 20,
                Component.translatable("mcaccessibility.addons.source")));
        source.setMaxLength(2048);
        source.setValue(addonSource);
        source.setResponder(value -> addonSource = value);
        Button install = addRenderableWidget(Button.builder(Component.translatable("mcaccessibility.addons.install"),
                button -> installAddon(false)).bounds(x, y + 68, width, 20).build());
        jei.active = install.active = !installingAddon;
    }

    private void installAddon(boolean jei) {
        String source = addonSource;
        if (installingAddon) return;
        if (!jei && source.isBlank()) {
            SpeechEngine.getInstance().speak(Component.translatable("mcaccessibility.addons.source").getString(), true);
            return;
        }
        installingAddon = true;
        Path game = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
        addonStatus = Component.translatable("mcaccessibility.addons.installing");
        rebuildWidgets();
        SpeechEngine.getInstance().speak(addonStatus.getString(), true);
        CompletableFuture.supplyAsync(() -> {
            try {
                return jei ? AddonInstaller.installJei(game, AddonInstaller.Loader.FABRIC)
                        : AddonInstaller.install(game, AddonInstaller.Loader.FABRIC, source);
            } catch (IOException | RuntimeException error) {
                throw new CompletionException(error);
            }
        }).whenComplete((file, error) -> minecraft.execute(() -> {
            installingAddon = false;
            addonStatus = error == null ? Component.translatable("mcaccessibility.addons.installed", file)
                    : Component.translatable("mcaccessibility.addons.failed", error.getCause().getMessage());
            if (minecraft.gui.screen() == this && activeTab == TAB_ADDONS) {
                rebuildWidgets();
                SpeechEngine.getInstance().speak(addonStatus.getString(), true);
            }
        }));
    }

    private void selectTab(int tabIndex) {
        if (tabIndex != activeTab) {
            activeTab = tabIndex;
            rebuildWidgets();
            SpeechEngine.getInstance().speak(Component.translatable(TAB_LABELS[tabIndex]).getString(), true);
        }
    }

    private void addGuideButton(int x, int y, int width, String label, boolean developerGuide) {
        Button button = addRenderableWidget(Button.builder(Component.translatable(label),
                btn -> this.minecraft.setScreenAndShow(new TutorialScreen(this, developerGuide)))
                .bounds(x, y, width, 20).build());
        button.setTooltip(Tooltip.create(Component.translatable(label + ".tooltip")));
    }

    // ==========================================
    // TAB 0: SYNTHESIZER
    // ==========================================
    private void initSynthesizerTab(int cx, int y, AccessibilityConfig config) {
        List<SpeechBackend> backends = SpeechEngine.getInstance().getAvailableBackends();

        // 1. Synthesizer Selection (width 310)
        CycleButton<SpeechBackend> synthButton = CycleButton.builder(
                b -> Component.literal(b.getName()),
                this.currentBackend
        ).withValues(backends).create(
                cx - 155, y, 310, 20,
                Component.translatable("mcaccessibility.synth.select"),
                (btn, newBackend) -> {
                    this.currentBackend = newBackend;
                    config.setTtsEngine(newBackend.getId());
                    config.setSelectedVoice("Default");
                    config.save();
                    rebuildWidgets();
                    SpeechEngine.getInstance().speak(Component.translatable("mcaccessibility.synth.select").getString() + ": " + newBackend.getName(), true);
                }
        );
        synthButton.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.synth.select.tooltip")));
        addRenderableWidget(synthButton);
        y += 24;

        // 2. Voice Selection (150) & Test (150)
        Button voiceBtn = addRenderableWidget(createVoiceButton(cx - 155, y, 150, 20));

        Button testBtn = addRenderableWidget(Button.builder(
                Component.translatable("mcaccessibility.gui.test"),
                btn -> SpeechEngine.getInstance().testSpeech()
        ).bounds(cx + 5, y, 150, 20).build());
        testBtn.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.gui.test_tooltip")));
        y += 24;

        // 3. Add Synthesizer (150) & Delete Synthesizer (150)
        Button addBtn = addRenderableWidget(Button.builder(
                Component.translatable("mcaccessibility.synth.add"),
                btn -> {
                    if (this.minecraft != null) {
                        this.minecraft.setScreenAndShow(new AddSynthesizerScreen(this));
                    }
                }
        ).bounds(cx - 155, y, 150, 20).build());
        addBtn.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.synth.add_tooltip")));

        this.deleteButton = addRenderableWidget(Button.builder(
                Component.translatable("mcaccessibility.synth.delete"),
                btn -> confirmDeleteSynthesizer()
        ).bounds(cx + 5, y, 150, 20).build());
        updateDeleteButtonState();
        y += 28;

        // 4. Status Information Card
        addRenderableOnly(new StringWidget(cx - 155, y, 310, 14,
                Component.literal("Активный движок: " + currentBackend.getName()), this.font));
        y += 16;

        String voiceInfo = config.getSelectedVoice() != null ? config.getSelectedVoice() : "Default";
        addRenderableOnly(new StringWidget(cx - 155, y, 310, 14,
                Component.literal("Текущий голос: " + voiceInfo), this.font));
        y += 16;

        if (currentBackend instanceof CustomCommandBackend customBackend) {
            String path = customBackend.getConfig().getExecutablePath();
            addRenderableOnly(new StringWidget(cx - 155, y, 310, 14,
                    Component.literal("Исполняемый файл: " + truncate(path, 40)), this.font));
        } else {
            addRenderableOnly(new StringWidget(cx - 155, y, 310, 14,
                    Component.literal("Тип: Встроенный системный синтезатор речи"), this.font));
        }
    }

    // ==========================================
    // TAB 1: SPEECH SETTINGS
    // ==========================================
    private void initSpeechTab(int cx, int y, AccessibilityConfig config) {
        RateSlider rate = addRenderableWidget(new RateSlider(cx - 155, y, 150, 20, config.getSpeechRate()));
        rate.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.speech.rate_tooltip")));
        VolumeSlider volume = addRenderableWidget(new VolumeSlider(cx + 5, y, 150, 20, config.getSpeechVolume()));
        volume.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.speech.volume_tooltip")));

        addSpeechToggle(cx - 155, y + 22, 150, "master", config.isMasterEnabled(),
                enabled -> SpeechEngine.getInstance().setVoiceoverEnabled(enabled, true));
        addSpeechToggle(cx + 5, y + 22, 150, "interrupt", config.isInterruptOnKeyPress(),
                config::setInterruptOnKeyPress);

        Button advanced = addRenderableWidget(Button.builder(Component.translatable("mcaccessibility.speech.advanced"),
                btn -> this.minecraft.setScreenAndShow(new AdvancedSettingsScreen(this)))
                .bounds(cx - 155, y + 46, 150, 20).build());
        advanced.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.speech.advanced_tooltip")));
        Button test = addRenderableWidget(Button.builder(Component.translatable("mcaccessibility.gui.test"),
                btn -> SpeechEngine.getInstance().testSpeech()).bounds(cx + 5, y + 46, 150, 20).build());
        test.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.gui.test_tooltip")));
    }

    private void initNarrationTab(int x, int y, int width, AccessibilityConfig config) {
        int columnWidth = (width - 6) / 2;
        int right = x + columnWidth + 6;
        addSpeechToggle(x, y, columnWidth, "screen", config.isScreenNarrationEnabled(), config::setScreenNarrationEnabled);
        addSpeechToggle(right, y, columnWidth, "chat", config.isChatNarrationEnabled(), config::setChatNarrationEnabled);
        addSpeechToggle(x, y + 22, columnWidth, "inventory", config.isInventoryNarrationEnabled(), config::setInventoryNarrationEnabled);
        addSpeechToggle(right, y + 22, columnWidth, "details", config.isDetailedTooltips(), config::setDetailedTooltips);
        addSpeechToggle(x, y + 44, columnWidth, "advancements", config.isAdvancementNarrationEnabled(), config::setAdvancementNarrationEnabled);
        addSpeechToggle(right, y + 44, columnWidth, "hints", config.isHintNarrationEnabled(), config::setHintNarrationEnabled);
        addSpeechToggle(x, y + 66, columnWidth, "held_item", config.isHeldItemNarrationEnabled(), config::setHeldItemNarrationEnabled);
        addSpeechToggle(right, y + 66, columnWidth, "f3", config.isF3NarrationEnabled(), config::setF3NarrationEnabled);
        addSpeechToggle(x, y + 88, columnWidth, "hotkeys", config.isNarrateHotkeys(), config::setNarrateHotkeys);
    }

    private void addSpeechToggle(int x, int y, int width, String name, boolean value, Consumer<Boolean> update) {
        String key = "mcaccessibility.speech." + name;
        CycleButton<Boolean> button = addRenderableWidget(CycleButton.onOffBuilder(value).create(x, y, width, 20,
                Component.translatable(key), (widget, enabled) -> {
                    update.accept(enabled);
                    AccessibilityConfig.get().save();
                }));
        button.setTooltip(Tooltip.create(Component.translatable(key + "_tooltip")));
    }

    private void updateDeleteButtonState() {
        if (deleteButton != null) {
            boolean isCustom = currentBackend instanceof CustomCommandBackend;
            deleteButton.active = isCustom;
            if (isCustom) {
                deleteButton.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.synth.delete_tooltip", currentBackend.getName())));
            } else {
                deleteButton.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.synth.delete_builtin_tooltip")));
            }
        }
    }

    private void confirmDeleteSynthesizer() {
        if (!(currentBackend instanceof CustomCommandBackend customBackend)) {
            SpeechEngine.getInstance().speak("Нельзя удалить встроенный синтезатор", true);
            return;
        }

        String synthName = customBackend.getName();
        String synthId = customBackend.getConfig().getId();

        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(new ConfirmScreen(
                    confirmed -> {
                        if (confirmed) {
                            AccessibilityConfig config = AccessibilityConfig.get();
                            config.removeCustomSynthesizer(synthId);
                            config.setTtsEngine("WINDOWS_SAPI");
                            config.setSelectedVoice("Default");
                            config.save();

                            SpeechEngine.getInstance().reloadCustomBackends();
                            SpeechEngine.getInstance().speak("Синтезатор " + synthName + " успешно удалён.", true);

                            if (this.minecraft != null) {
                                this.minecraft.setScreenAndShow(new AccessibilitySettingsScreen(this.parent));
                            }
                        } else {
                            if (this.minecraft != null) {
                                this.minecraft.setScreenAndShow(this);
                            }
                        }
                    },
                    Component.translatable("mcaccessibility.synth.delete_confirm_title"),
                    Component.translatable("mcaccessibility.synth.delete_confirm_msg", synthName),
                    Component.translatable("mcaccessibility.synth.delete"),
                    CommonComponents.GUI_CANCEL
            ));
        }
    }

    private Button createVoiceButton(int x, int y, int width, int height) {
        AccessibilityConfig config = AccessibilityConfig.get();
        String curVoice = config.getSelectedVoice();
        Button btn = Button.builder(
                Component.translatable("mcaccessibility.voice.select", truncate(curVoice, 8)),
                b -> {
                    if (this.minecraft != null) {
                        this.minecraft.setScreenAndShow(new VoiceSelectionScreen(this));
                    }
                }
        ).bounds(x, y, width, height).build();
        btn.setTooltip(Tooltip.create(Component.translatable("mcaccessibility.voice.select.tooltip")));
        return btn;
    }

    private static String truncate(String text, int max) {
        if (text == null) return "Default";
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == InputConstants.KEY_PAGEUP || key == InputConstants.KEY_PAGEDOWN) {
            int direction = key == InputConstants.KEY_PAGEUP ? -1 : 1;
            selectTab(Math.floorMod(activeTab + direction, TAB_LABELS.length));
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        AccessibilityConfig.get().save();
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(parent);
        }
    }

    private static class RateSlider extends AbstractSliderButton {
        public RateSlider(int x, int y, int width, int height, int initialRate) {
            super(x, y, width, height, Component.empty(), (initialRate + 10.0) / 20.0);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            int rate = (int) Math.round(this.value * 20.0) - 10;
            String rateStr = (rate > 0 ? "+" + rate : String.valueOf(rate));
            this.setMessage(Component.translatable("mcaccessibility.speech.rate").append(": " + rateStr));
        }

        @Override
        protected void applyValue() {
            int rate = (int) Math.round(this.value * 20.0) - 10;
            AccessibilityConfig.get().setSpeechRate(rate);
        }
    }

    private static class VolumeSlider extends AbstractSliderButton {
        public VolumeSlider(int x, int y, int width, int height, int initialVolume) {
            super(x, y, width, height, Component.empty(), initialVolume / 100.0);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            int vol = (int) Math.round(this.value * 100.0);
            this.setMessage(Component.translatable("mcaccessibility.speech.volume").append(": " + vol + "%"));
        }

        @Override
        protected void applyValue() {
            int vol = (int) Math.round(this.value * 100.0);
            AccessibilityConfig.get().setSpeechVolume(vol);
        }
    }
}
