package com.github.lostcra.mcaccessibility.pixelmon;

import com.pixelmonmod.pixelmon.entities.pixelmon.PixelmonEntity;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.NarratorStatus;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.text.ChatType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = PixelmonAccess.ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final NativeScreens SCREENS = new NativeScreens();
    private static final InventoryNavigation INVENTORY = new InventoryNavigation();
    private static final MinecraftScreens MINECRAFT_SCREENS = new MinecraftScreens();
    private static ItemStack held = ItemStack.EMPTY;
    private static int hotbar = -1;
    private static String tooltip;
    private static long tooltipSeen;
    private static boolean chat = true;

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
                || INVENTORY.key(event.getGui(), key, modifiers)
                || SCREENS.key(event.getGui(), key, modifiers)
                || MINECRAFT_SCREENS.key(event.getGui(), key, event.getScanCode(), modifiers)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft client = Minecraft.getInstance();
        SCREENS.update(client.screen);
        MINECRAFT_SCREENS.update(client.screen);
        INVENTORY.update(client.screen);
        if (client.player == null || client.screen != null || !PixelmonText.enabled()) {
            held = ItemStack.EMPTY;
            hotbar = -1;
            return;
        }
        ItemStack current = client.player.getMainHandItem();
        int selection = client.player.inventory.selected;
        if (hotbar >= 0 && (hotbar != selection || !ItemStack.matches(current, held))) {
            PixelmonText.say(PixelmonText.item(current), true);
        }
        if (!ItemStack.matches(current, held)) held = current.copy();
        hotbar = selection;
    }

    @SubscribeEvent
    public static void tooltip(RenderTooltipEvent.PostText event) {
        if (!PixelmonText.enabled() || INVENTORY.focused(Minecraft.getInstance().screen) || event.getStack().isEmpty()) return;
        Set<String> lines = new LinkedHashSet<>();
        event.getLines().forEach(line -> PixelmonText.add(lines, line.getString()));
        PixelmonText.expandItemDescription(event.getStack(), lines);
        String text = lines.isEmpty() ? PixelmonText.item(event.getStack()) : PixelmonText.sentences(lines);
        long now = System.nanoTime();
        if (!text.equals(tooltip) || now - tooltipSeen > 500_000_000L) PixelmonText.say(text, true);
        tooltip = text;
        tooltipSeen = now;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void chat(ClientChatReceivedEvent event) {
        if (!chat) return;
        NarratorStatus vanilla = Minecraft.getInstance().options.narratorStatus;
        ChatType type = event.getType();
        if (type != ChatType.GAME_INFO && (vanilla == NarratorStatus.ALL
                || vanilla == NarratorStatus.CHAT && type == ChatType.CHAT
                || vanilla == NarratorStatus.SYSTEM && type == ChatType.SYSTEM)) return;
        PixelmonText.say(event.getMessage().getString(), type == ChatType.GAME_INFO);
    }

    @SubscribeEvent
    public static void draw(GuiScreenEvent.DrawScreenEvent.Post event) {
        SCREENS.draw(event.getGui(), event.getMatrixStack());
        MINECRAFT_SCREENS.draw(event.getGui(), event.getMatrixStack());
        INVENTORY.draw(event.getGui(), event.getMatrixStack());
    }

    private static boolean shortcut(Minecraft client, int key, int modifiers) {
        if (key == GLFW.GLFW_KEY_LEFT_CONTROL || key == GLFW.GLFW_KEY_RIGHT_CONTROL) PixelmonText.stop();
        int chord = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
        if ((modifiers & chord) != chord) return false;
        if (key == GLFW.GLFW_KEY_A) {
            PixelmonText.toggle();
            return true;
        }
        if (!PixelmonText.enabled()) return false;
        if (key == GLFW.GLFW_KEY_C) {
            chat = !chat;
            PixelmonText.say(PixelmonText.tr(chat ? "minecraft.chat.on" : "minecraft.chat.off"), true);
            return true;
        }
        if (key == GLFW.GLFW_KEY_P && client.player != null && client.screen == null) {
            client.setScreen(new PartyScreen());
            return true;
        }
        if (key == GLFW.GLFW_KEY_R && client.screen == null && client.player != null) {
            if (client.hitResult instanceof EntityRayTraceResult
                    && ((EntityRayTraceResult) client.hitResult).getEntity() instanceof PixelmonEntity) {
                PixelmonEntity entity = (PixelmonEntity) ((EntityRayTraceResult) client.hitResult).getEntity();
                String summary = PixelmonText.pokemon(entity.getPokemon(), false);
                if (entity.getBossTier() != null && entity.getBossTier().isBoss()) {
                    summary = PixelmonText.tr("pokemon.boss", summary, entity.getBossTier().getName());
                }
                PixelmonText.say(summary, true);
            } else {
                PixelmonText.say(PixelmonText.item(client.player.getMainHandItem()), true);
            }
            return true;
        }
        return false;
    }
}
