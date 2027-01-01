package com.github.lostcra.mcaccessibility.forge;


import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.HandSide;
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
    private static ItemStack offhand = ItemStack.EMPTY;
    private static final AdvancementReader ADVANCEMENTS = new AdvancementReader();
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
                || ADVANCEMENTS.key(event.getGui(), key, modifiers)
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
        ADVANCEMENTS.update(client.screen);
        readHeldItem(client);
        if (client.player != null && ForgeSpeech.enabled()) ToastReader.update(client.getToasts());
        if (!client.options.renderDebug || client.player == null || !ForgeSpeech.enabled()
                || !ForgeSpeech.config().isF3NarrationEnabled()) {
            if (debugRead && !client.options.renderDebug && client.player != null && ForgeSpeech.config().isF3NarrationEnabled()) {
                ForgeSpeech.speak(I18n.get("mcaccessibility.f3.closed"));
            }
            debugRead = false;
        }
    }

    private static void readHeldItem(Minecraft client) {
        if (client.player == null || !ForgeSpeech.enabled() || !ForgeSpeech.config().isHeldItemNarrationEnabled()) {
            held = offhand = ItemStack.EMPTY;
            hotbar = -1;
            return;
        }
        ItemStack main = client.player.getMainHandItem();
        ItemStack off = client.player.getOffhandItem();
        int selection = client.player.inventory.selected;
        boolean mainChanged = hotbar != selection || changed(main, held);
        boolean offChanged = changed(off, offhand);
        if (hotbar >= 0 && (mainChanged || offChanged)) {
            boolean right = client.player.getMainArm() == HandSide.RIGHT;
            List<String> changes = new ArrayList<>();
            if (mainChanged) changes.add(hand(main, right));
            if (offChanged) changes.add(hand(off, !right));
            ForgeSpeech.say(ForgeSpeech.sentences(changes), client.screen == null);
        }
        if (mainChanged) held = main.copy();
        if (offChanged) offhand = off.copy();
        hotbar = selection;
    }

    private static String hand(ItemStack stack, boolean right) {
        return I18n.get("mcaccessibility.held_item." + (right ? "right" : "left"), ForgeSpeech.item(stack));
    }

    // Damage, stack size and other live metadata are not new selections.
    private static boolean changed(ItemStack current, ItemStack previous) {
        return current.isEmpty() != previous.isEmpty() || current.getItem() != previous.getItem()
                || !current.getHoverName().getString().equals(previous.getHoverName().getString());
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
                || !ForgeSpeech.enabled() || !ForgeSpeech.config().isF3NarrationEnabled()) return;
        List<String> lines = new ArrayList<>();
        if (client.showOnlyReducedInfo()) {
            lines.add(I18n.get("mcaccessibility.f3.title"));
        } else {
            BlockPos pos = client.player.blockPosition();
            ResourceLocation biome = client.level.getBiome(pos).getRegistryName();
            lines.add(I18n.get("mcaccessibility.f3.summary",
                    Math.round(client.player.getX() * 10) / 10.0, Math.round(client.player.getY() * 10) / 10.0,
                    Math.round(client.player.getZ() * 10) / 10.0, pos.getX(), pos.getY(), pos.getZ(),
                    I18n.get("mcaccessibility.f3." + client.player.getDirection().getName()),
                    biome == null ? I18n.get("mcaccessibility.f3.unknown_biome")
                            : I18n.get("biome." + biome.getNamespace() + "." + biome.getPath()),
                    client.level.getMaxLocalRawBrightness(pos)));
            if (client.hitResult instanceof BlockRayTraceResult
                    && client.hitResult.getType() == RayTraceResult.Type.BLOCK) {
                BlockPos hit = ((BlockRayTraceResult) client.hitResult).getBlockPos();
                lines.add(I18n.get("mcaccessibility.f3.target_block", client.level.getBlockState(hit).getBlock().getName().getString(),
                        hit.getX(), hit.getY(), hit.getZ()));
            } else if (client.hitResult instanceof EntityRayTraceResult) {
                lines.add(I18n.get("mcaccessibility.f3.target_entity",
                        ((EntityRayTraceResult) client.hitResult).getEntity().getDisplayName().getString()));
            }
            lines.add(I18n.get("mcaccessibility.f3.day", client.level.getDayTime() / 24000L));
        }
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
