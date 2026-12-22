package com.github.lostcra.mcaccessibility.forge;


import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AccessibilityScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.client.settings.NarratorStatus;
import net.minecraft.item.ItemStack;

import net.minecraft.util.text.ChatType;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ForgeAccessibility.ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final InventoryNavigation INVENTORY = new InventoryNavigation();
    private static final MinecraftScreens MINECRAFT_SCREENS = new MinecraftScreens();
    private static ItemStack held = ItemStack.EMPTY;
    private static int hotbar = -1;
    private static String tooltip;
    private static long tooltipSeen;
    private static Screen tooltipScreen;
    private static boolean debugRead;

    private ClientEvents() {}

    @SubscribeEvent
    public static void onKey(InputEvent.KeyInputEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (event.getAction() == GLFW.GLFW_PRESS && client.screen == null) {
            shortcut(client, event.getKey(), event.getModifiers());
        }
    }

    @SubscribeEvent
    public static void onScreenKey(GuiScreenEvent.KeyboardKeyPressedEvent.Pre event) {
        Minecraft client = Minecraft.getInstance();
        int key = event.getKeyCode();
        int modifiers = event.getModifiers();
        if (shortcut(client, key, modifiers)
                || ForgeAccessibility.screenKey(event.getGui(), key, modifiers)
                || INVENTORY.key(event.getGui(), key, modifiers)
                || MINECRAFT_SCREENS.key(event.getGui(), key, event.getScanCode(), modifiers)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        ForgeAccessibility.update(client.screen);
        MINECRAFT_SCREENS.update(client.screen);
        INVENTORY.update(client.screen);
        readHeldItem(client);
        if (!client.options.renderDebug || client.player == null || !ForgeSpeech.enabled()
                || !ForgeSpeech.config().isF3NarrationEnabled()) {
            if (debugRead && !client.options.renderDebug && client.player != null && ForgeSpeech.config().isF3NarrationEnabled()) {
                ForgeSpeech.speak(I18n.get("mcaccessibility.f3.closed"));
            }
            debugRead = false;
        }
    }

    private static void readHeldItem(Minecraft client) {
        if (client.player == null || client.screen != null || !ForgeSpeech.enabled()) {
            held = ItemStack.EMPTY;
            hotbar = -1;
            return;
        }
        ItemStack current = client.player.getMainHandItem();
        int selection = client.player.inventory.selected;
        if (ForgeSpeech.config().isHeldItemNarrationEnabled() && hotbar >= 0
                && (hotbar != selection || !ItemStack.matches(current, held))) {
            ForgeSpeech.say(ForgeSpeech.item(current), true);
        }
        if (!ItemStack.matches(current, held)) held = current.copy();
        hotbar = selection;
    }

    @SubscribeEvent
    public static void tooltip(RenderTooltipEvent.PostText event) {
        if (!ForgeSpeech.enabled() || event.getStack().isEmpty()) return;
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof ContainerScreen) {
            if (!ForgeSpeech.config().isInventoryNarrationEnabled()) return;
        } else if (!ForgeSpeech.config().isDetailedTooltips()) return;
        String text = ForgeSpeech.item(event.getStack(), event.getLines());
        long now = System.nanoTime();
        if (screen != tooltipScreen || !text.equals(tooltip) || now - tooltipSeen > 500_000_000L) ForgeSpeech.speak(text);
        tooltipScreen = screen;
        tooltip = text;
        tooltipSeen = now;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void debugText(RenderGameOverlayEvent.Text event) {
        Minecraft client = Minecraft.getInstance();
        if (debugRead || client.screen != null || client.player == null || !client.options.renderDebug
                || !ForgeSpeech.enabled() || !ForgeSpeech.config().isF3NarrationEnabled()
                || (event.getLeft().isEmpty() && event.getRight().isEmpty())) return;
        List<String> lines = new ArrayList<>();
        lines.add(I18n.get("mcaccessibility.f3.title"));
        appendDebugLines(lines, event.getLeft());
        appendDebugLines(lines, event.getRight());
        ForgeSpeech.speak(ForgeSpeech.sentences(lines));
        debugRead = true;
    }

    private static void appendDebugLines(List<String> lines, List<String> column) {
        for (String line : column) {
            if (line == null) continue;
            String text = TextFormatting.stripFormatting(line).trim();
            if (!text.isEmpty()) lines.add(text);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void chat(ClientChatReceivedEvent event) {
        if (!ForgeSpeech.config().isChatNarrationEnabled()) return;
        NarratorStatus vanilla = Minecraft.getInstance().options.narratorStatus;
        ChatType type = event.getType();
        if (type != ChatType.GAME_INFO && (vanilla == NarratorStatus.ALL
                || vanilla == NarratorStatus.CHAT && type == ChatType.CHAT
                || vanilla == NarratorStatus.SYSTEM && type == ChatType.SYSTEM)) return;
        ForgeSpeech.say(event.getMessage().getString(), type == ChatType.GAME_INFO);
    }

    @SubscribeEvent
    public static void draw(GuiScreenEvent.DrawScreenEvent.Post event) {
        ForgeAccessibility.draw(event.getGui(), event.getMatrixStack());
        MINECRAFT_SCREENS.draw(event.getGui(), event.getMatrixStack(), event.getMouseX(), event.getMouseY());
        INVENTORY.draw(event.getGui(), event.getMatrixStack());
    }

    @SubscribeEvent
    public static void settings(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.getGui() instanceof AccessibilityScreen)) return;
        net.minecraft.client.gui.screen.Screen parent = event.getGui();
        int width = Math.min(150, parent.width / 2 - 8);
        event.addWidget(new Button(parent.width / 2 - width - 4, 5, width, 20,
                new TranslationTextComponent("mcaccessibility.settings.title"),
                button -> Minecraft.getInstance().setScreen(new ForgeSettingsScreen(parent))));
    }

    private static boolean shortcut(Minecraft client, int key, int modifiers) {
        if (key == GLFW.GLFW_KEY_LEFT_CONTROL || key == GLFW.GLFW_KEY_RIGHT_CONTROL
                || ForgeSpeech.config().isInterruptOnKeyPress()) ForgeSpeech.stop();
        int chord = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
        if ((modifiers & chord) != chord) return false;
        if (key == GLFW.GLFW_KEY_S) {
            client.setScreen(new ForgeSettingsScreen(client.screen));
            return true;
        }
        if (key == GLFW.GLFW_KEY_A) {
            ForgeSpeech.toggle();
            return true;
        }
        if (!ForgeSpeech.enabled()) return false;
        if (key == GLFW.GLFW_KEY_C) {
            ForgeSpeech.toggleChat();
            return true;
        }
        if (ForgeAccessibility.shortcut(client, key)) return true;
        if (key == GLFW.GLFW_KEY_F && client.screen == null && client.player != null
                && ForgeSpeech.config().isF3NarrationEnabled()) {
            client.options.renderDebug = true;
            debugRead = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_R && client.screen == null && client.player != null) {
            ForgeSpeech.say(ForgeSpeech.item(client.player.getMainHandItem()), true);
            return true;
        }
        return false;
    }
}
