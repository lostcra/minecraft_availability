package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.api.ScreenLabel;
import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import com.github.lostcra.mcaccessibility.legacy.LegacyLabelButton;
import com.github.lostcra.mcaccessibility.legacy.LegacyScreenLabels;
import com.github.lostcra.mcaccessibility.legacy.LegacySettingsScreen;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ScreenNarrationMixin implements LegacyScreenLabels {
    @Shadow protected abstract <T extends AbstractWidget> T addButton(T button);

    @Inject(method = "init(Lnet/minecraft/client/Minecraft;II)V", at = @At("RETURN"))
    private void addRegisteredLabels(Minecraft client, int width, int height, CallbackInfo ci) {
        LegacyAccessibility.addRegisteredLabels((Screen) (Object) this);
        if ((Object) this instanceof AccessibilityOptionsScreen) {
            Screen parent = (Screen) (Object) this;
            int buttonWidth = Math.min(150, width / 2 - 8);
            addButton(new Button(width / 2 - buttonWidth - 4, 5, buttonWidth, 20,
                    new TranslatableComponent("mcaccessibility.settings.title"),
                    button -> client.setScreen(new LegacySettingsScreen(parent))));
        }
    }

    @Inject(method = "sendMessage(Ljava/lang/String;Z)V", at = @At("HEAD"), cancellable = true)
    private void runClientCommands(String message, boolean addToHistory, CallbackInfo ci) {
        String[] parts = message.trim().split("\\s+");
        if (!parts[0].equalsIgnoreCase("/accessibility") && !parts[0].equalsIgnoreCase("/mcaccess")) return;
        Minecraft client = Minecraft.getInstance();
        if (addToHistory) client.gui.getChat().addRecentChat(message);
        ci.cancel();
        String command = parts.length > 1 ? parts[1] : "";
        switch (command) {
            case "":
                client.tell(() -> client.setScreen(new LegacySettingsScreen(client.screen)));
                return;
            case "toggle": LegacySpeech.toggle(); return;
            case "chat": LegacySpeech.toggleChat(); return;
            case "test": LegacySpeech.test(); return;
            case "rate":
            case "volume":
                if (parts.length == 3) {
                    try {
                        int value = Integer.parseInt(parts[2]);
                        AccessibilityConfig config = AccessibilityConfig.get();
                        if ("rate".equals(command)) config.setSpeechRate(value);
                        else config.setSpeechVolume(value);
                        config.save();
                        LegacySpeech.test();
                        return;
                    } catch (NumberFormatException ignored) {
                        // Show the local command syntax below.
                    }
                }
                break;
            default:
                break;
        }
        client.gui.getChat().addMessage(new TextComponent("/accessibility [toggle | chat | test | rate <-10..10> | volume <0..100>]"));
    }

    @Override
    public void mcaccess$addLabel(ScreenLabel label) {
        addButton(new LegacyLabelButton(label));
    }
}
