package com.github.lostcra.mcaccessibility.pixelmon;

import com.google.gson.JsonObject;
import com.pixelmonmod.pixelmon.client.gui.npc.ShopkeeperScreen;
import com.pixelmonmod.pixelmon.entities.npcs.registry.ShopkeeperChat;
import net.minecraft.client.Minecraft;

final class NpcRussian {
    private static final JsonObject DIALOGUE = PixelmonRussianPack.readBundled("npc_dialogue_ru.json");

    private NpcRussian() {}

    static String translate(String source) {
        if (source == null || source.isEmpty() || !"ru_ru".equalsIgnoreCase(
                Minecraft.getInstance().getLanguageManager().getSelected().getCode())) return source;
        String[] lines = source.split("\\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String direct = lookup(lines[i]);
            if (direct != null) {
                lines[i] = direct;
                continue;
            }
            // Some NPC chat packets prefix the stock dialogue with a speaker name.
            int separator = lines[i].indexOf(": ");
            if (separator < 0) continue;
            String translation = lookup(lines[i].substring(separator + 2));
            if (translation != null) lines[i] = lines[i].substring(0, separator + 2) + translation;
        }
        return String.join("\n", lines);
    }

    private static String lookup(String source) {
        String key = net.minecraft.util.text.TextFormatting.stripFormatting(source).trim();
        return DIALOGUE.has(key) ? DIALOGUE.get(key).getAsString() : null;
    }

    static void translateShop() {
        ShopkeeperChat chat = ShopkeeperScreen.chat;
        if (chat == null) return;
        String hello = translate(chat.hello);
        String goodbye = translate(chat.goodbye);
        if (!java.util.Objects.equals(hello, chat.hello) || !java.util.Objects.equals(goodbye, chat.goodbye)) {
            ShopkeeperScreen.chat = new ShopkeeperChat(hello, goodbye);
        }
    }
}
