package com.github.lostcra.mcaccessibility.forge;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.config.CustomSynthesizerConfig;
import com.github.lostcra.mcaccessibility.config.SynthesizerFinder;
import com.github.lostcra.mcaccessibility.tts.SpeechBackend;
import com.mojang.blaze3d.matrix.MatrixStack;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import org.lwjgl.glfw.GLFW;

public final class ForgeSettingsScreen extends Screen {
    private final Screen parent;
    private final AccessibilityConfig config = AccessibilityConfig.get();
    private final boolean speechPage;
    private Button engineButton;
    private Button voiceButton;

    public ForgeSettingsScreen(Screen parent) {
        this(parent, false);
    }

    private ForgeSettingsScreen(Screen parent, boolean speechPage) {
        super(new TranslationTextComponent("mcaccessibility.settings.title"));
        this.parent = parent;
        this.speechPage = speechPage;
    }

    @Override
    protected void init() {
        int x = width / 2 - 154;
        if (speechPage) {
            engineButton = button(x, 32, engineLabel(), this::nextEngine);
            voiceButton = button(x + 156, 32, voiceLabel(), this::nextVoice);
            button(x, 56, tr("gui.test"), ForgeSpeech::test);
            button(x + 156, 56, tr("add_synth.autodetect"), this::detectSynthesizers);
            slider(x, 80, "speech.rate", -10, 10, config::getSpeechRate, config::setSpeechRate);
            slider(x + 156, 80, "speech.volume", 0, 100, config::getSpeechVolume, config::setSpeechVolume);
            toggle(x, 104, "advanced.emojis", config::isReadEmojis, config::setReadEmojis);
            toggle(x + 156, 104, "speech.interrupt", config::isInterruptOnKeyPress, config::setInterruptOnKeyPress);
            cycle(x, 128, "advanced.punct", config::getPunctuationMode, config::setPunctuationMode,
                    "NONE", "SOME", "ALL");
            cycle(x + 156, 128, "advanced.capitals", config::getCapitalMode, config::setCapitalMode,
                    "OFF", "WORD", "PITCH", "BEEP");
        } else {
            toggle(x, 32, "speech.master", config::isMasterEnabled, enabled -> ForgeSpeech.toggle());
            toggle(x + 156, 32, "speech.chat", config::isChatNarrationEnabled, config::setChatNarrationEnabled);
            toggle(x, 56, "speech.screen", config::isScreenNarrationEnabled, config::setScreenNarrationEnabled);
            toggle(x + 156, 56, "speech.inventory", config::isInventoryNarrationEnabled, config::setInventoryNarrationEnabled);
            toggle(x, 80, "speech.details", config::isDetailedTooltips, config::setDetailedTooltips);
            toggle(x + 156, 80, "speech.held_item", config::isHeldItemNarrationEnabled, config::setHeldItemNarrationEnabled);

            toggle(x, 104, "advanced.inv_keys", config::isKeyboardInventoryNav, config::setKeyboardInventoryNav);
            toggle(x, 128, "speech.advancements", config::isAdvancementNarrationEnabled, config::setAdvancementNarrationEnabled);
            toggle(x + 156, 128, "speech.hints", config::isHintNarrationEnabled, config::setHintNarrationEnabled);
            toggle(x + 156, 104, "speech.f3", config::isF3NarrationEnabled, config::setF3NarrationEnabled);
        }
        button(x, 152, tr(speechPage ? "tab.narration" : "tab.synthesizer"), this::switchTab);
        button(x + 156, 152, tr("addons.title"), () -> minecraft.setScreen(new ForgeAddonsScreen(this)));
        button(width / 2 - 75, 176, new TranslationTextComponent("gui.done"), this::onClose);
    }

    private boolean discovering;

    private void detectSynthesizers() {
        if (discovering) return;
        discovering = true;
        CompletableFuture.supplyAsync(SynthesizerFinder::findAll).whenComplete((found, error) -> minecraft.execute(() -> {
            discovering = false;
            if (error == null) {
                for (SynthesizerFinder.DiscoveredSynthesizer synth : found) {
                    if (config.getCustomSynthesizers().stream().noneMatch(entry ->
                            entry != null && synth.getExecutablePath().equalsIgnoreCase(entry.getExecutablePath()))) {
                        config.getCustomSynthesizers().add(new CustomSynthesizerConfig(UUID.randomUUID().toString(),
                                synth.getName(), synth.getExecutablePath(), synth.getArgsPattern(), synth.isUseStdin()));
                    }
                }
                config.save();
                ForgeSpeech.reloadCustom();
            }
        }));
    }

    private void nextEngine() {
        List<SpeechBackend> engines = ForgeSpeech.availableBackends();
        SpeechBackend current = ForgeSpeech.backend();
        SpeechBackend next = engines.get((engines.indexOf(current) + 1) % engines.size());
        ForgeSpeech.stop();
        config.setTtsEngine(next.getId());
        config.setSelectedVoice("Default");
        config.save();
        engineButton.setMessage(engineLabel());
        voiceButton.setMessage(voiceLabel());
        ForgeSpeech.speak(next.getName());
    }

    private void nextVoice() {
        List<String> voices = ForgeSpeech.backend().getAvailableVoices();
        if (voices.isEmpty()) return;
        int index = voices.indexOf(config.getSelectedVoice());
        config.setSelectedVoice(voices.get((index + 1) % voices.size()));
        config.save();
        voiceButton.setMessage(voiceLabel());
        ForgeSpeech.speak(voiceButton.getMessage().getString());
    }

    private ITextComponent engineLabel() {
        ITextComponent label = tr("synth.select");
        return label.copy().append(": ").append(ForgeSpeech.backend().getName());
    }

    private ITextComponent voiceLabel() {
        return tr("voice.select", config.getSelectedVoice());
    }

    private Button button(int x, int y, ITextComponent message, Runnable action) {
        return addButton(new Button(x, y, 150, 20, message, button -> action.run()));
    }

    private void toggle(int x, int y, String key, BooleanSupplier get, Consumer<Boolean> set) {
        addButton(new Button(x, y, 150, 20, toggleLabel(key, get.getAsBoolean()), button -> {
            set.accept(!get.getAsBoolean());
            config.save();
            button.setMessage(toggleLabel(key, get.getAsBoolean()));
            ForgeSpeech.speak(button.getMessage().getString());
        }));
    }

    private void slider(int x, int y, String key, int min, int max, IntSupplier get, IntConsumer set) {
        addButton(new AbstractSlider(x, y, 150, 20, valueLabel(key, get.getAsInt()),
                (get.getAsInt() - min) / (double) (max - min)) {
            @Override
            protected void updateMessage() {
                setMessage(valueLabel(key, get.getAsInt()));
            }

            @Override
            protected void applyValue() {
                set.accept(min + (int) Math.round(this.value * (max - min)));
                config.save();
                ForgeSpeech.speak(valueLabel(key, get.getAsInt()).getString());
            }
        });
    }

    private void cycle(int x, int y, String key, java.util.function.Supplier<String> get,
                       Consumer<String> set, String... values) {
        addButton(new Button(x, y, 150, 20, modeLabel(key, get.get()), button -> {
            int current = java.util.Arrays.asList(values).indexOf(get.get());
            set.accept(values[(current + 1) % values.length]);
            config.save();
            button.setMessage(modeLabel(key, get.get()));
            ForgeSpeech.speak(button.getMessage().getString());
        }));
    }

    private static ITextComponent modeLabel(String key, String mode) {
        return tr(key).copy().append(": ").append(tr(key + "." + mode.toLowerCase(java.util.Locale.ROOT)));
    }

    private void switchTab() {
        minecraft.setScreen(new ForgeSettingsScreen(parent, !speechPage));
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_PAGE_UP || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            switchTab();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(MatrixStack pose, int mouseX, int mouseY, float delta) {
        renderBackground(pose);
        drawCenteredString(pose, font, title, width / 2, 12, 0xFFFFFF);
        super.render(pose, mouseX, mouseY, delta);
    }

    private static ITextComponent valueLabel(String key, int value) {
        return tr(key).copy().append(": ").append(Integer.toString(value));
    }

    private static ITextComponent toggleLabel(String key, boolean enabled) {
        return tr(key).copy().append(": ").append(new TranslationTextComponent(enabled ? "options.on" : "options.off"));
    }

    private static ITextComponent tr(String key, Object... args) {
        return new TranslationTextComponent("mcaccessibility." + key, args);
    }
}
