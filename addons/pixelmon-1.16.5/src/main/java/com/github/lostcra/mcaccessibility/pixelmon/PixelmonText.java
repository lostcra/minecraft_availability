package com.github.lostcra.mcaccessibility.pixelmon;

import com.github.lostcra.mcaccessibility.tts.SpeechTextProcessor;
import com.mojang.text2speech.Narrator;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.pokemon.ability.Ability;
import com.pixelmonmod.pixelmon.battles.attacks.Attack;
import com.pixelmonmod.pixelmon.battles.attacks.ImmutableAttack;
import com.pixelmonmod.pixelmon.battles.status.StatusType;
import com.pixelmonmod.pixelmon.client.gui.battles.PixelmonClientData;
import com.pixelmonmod.pixelmon.items.PixelmonItem;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.chat.NarratorChatListener;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import org.apache.logging.log4j.LogManager;

final class PixelmonText {
    private static Narrator narrator;
    private static boolean initialized;
    private static boolean enabled = true;

    private PixelmonText() {}

    static boolean enabled() {
        return enabled;
    }

    static void toggle() {
        enabled = !enabled;
        deliver(tr(enabled ? "speech.on" : "speech.off"), true);
    }

    static void say(String text, boolean interrupt) {
        if (enabled) deliver(text, interrupt);
    }

    private static void deliver(String text, boolean interrupt) {
        if (text == null || text.trim().isEmpty()) return;
        if (!initialized) {
            initialized = true;
            try {
                for (Field field : NarratorChatListener.class.getDeclaredFields()) {
                    if (field.getType() == Narrator.class) {
                        field.setAccessible(true);
                        narrator = (Narrator) field.get(NarratorChatListener.INSTANCE);
                        break;
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException error) {
                LogManager.getLogger(PixelmonAccess.ID).warn("Could not use the Minecraft narrator", error);
            }
        }
        if (narrator != null && narrator.active()) narrator.say(SpeechTextProcessor.translateEmojis(text), interrupt);
    }

    static void stop() {
        if (narrator != null && narrator.active()) narrator.clear();
    }

    static boolean isPixelmonItem(ItemStack stack) {
        ResourceLocation id = stack.getItem().getRegistryName();
        return !stack.isEmpty() && id != null && ("pixelmon".equals(id.getNamespace()) || "tcg".equals(id.getNamespace()));
    }

    static String item(ItemStack stack) {
        if (stack.isEmpty()) return tr("empty");
        Set<String> details = new LinkedHashSet<>();
        details.add(stack.getHoverName().getString());
        if (stack.getCount() > 1) details.add(tr("item.count", stack.getCount()));
        stack.getTooltipLines(Minecraft.getInstance().player, ITooltipFlag.TooltipFlags.NORMAL)
                .forEach(line -> add(details, line.getString()));
        expandItemDescription(stack, details);
        return sentences(details);
    }

    static void expandItemDescription(ItemStack stack, Set<String> details) {
        if (!(stack.getItem() instanceof PixelmonItem)) return;
        String text = ((PixelmonItem) stack.getItem()).getTooltipText(stack);
        if (text == null || text.trim().isEmpty()) return;
        details.removeIf(line -> I18n.get("gui.tooltip.collapsed").equals(TextFormatting.stripFormatting(line)));
        for (String line : text.split("\\r?\\n")) add(details, TextFormatting.stripFormatting(line));
    }

    static String pokemon(Pokemon pokemon, boolean details) {
        if (pokemon == null) return tr("empty");
        String name = pokemon.getFormattedDisplayName().getString();
        if (pokemon.isEgg()) return name;
        List<String> info = new ArrayList<>();
        info.add(tr("pokemon.hp", name, pokemon.getPokemonLevel(), pokemon.getHealth(), pokemon.getMaxHealth()));
        if (pokemon.isFainted()) info.add(tr("pokemon.fainted"));
        if (details) {
            Ability ability = pokemon.getAbility();
            if (ability != null) {
                String key = ability.getTranslationKey();
                String title = I18n.exists(key) ? I18n.get(key) : ability.getName();
                info.add(tr("pokemon.ability", title));
                if (I18n.exists(key + ".description")) info.add(I18n.get(key + ".description"));
            }
            for (Attack attack : pokemon.getMoveset()) {
                if (attack != null) info.add(move(attack));
            }
            if (!pokemon.getHeldItem().isEmpty()) info.add(tr("pokemon.held", item(pokemon.getHeldItem())));
        }
        return sentences(info);
    }

    static String move(Attack attack) {
        if (attack == null || attack.getMove() == null) return "";
        ImmutableAttack move = attack.getMove();
        String name = I18n.exists(move.getTranslationKey()) ? I18n.get(move.getTranslationKey()) : move.getAttackName();
        List<String> details = new ArrayList<>();
        details.add(tr("move.pp", name, attack.pp, attack.getMaxPP()));
        if (attack.getType() != null) details.add(I18n.get(attack.getType().getTranslationKey()));
        if (move.getBasePower() > 0) details.add(tr("move.power", move.getBasePower()));
        if (move.getAccuracy() > 0) details.add(tr("move.accuracy", move.getAccuracy()));
        if (I18n.exists(move.getDescriptionKey())) details.add(I18n.get(move.getDescriptionKey()));
        return sentences(details);
    }

    static String combatant(PixelmonClientData pokemon, boolean opponent) {
        String name = pokemon.getDisplayName();
        if (pokemon.bossTier != null && pokemon.bossTier.isBoss()) {
            name = tr("pokemon.boss", name, pokemon.bossTier.getName());
        }
        double health = pokemon.health == null ? -1 : pokemon.health.get();
        String summary = tr("pokemon.level", name, pokemon.level);
        if (health >= 0 && pokemon.maxHealth > 0) {
            summary = opponent ? tr("pokemon.percent", name, pokemon.level,
                    Math.max(0, Math.min(100, Math.round(100 * health / pokemon.maxHealth))))
                    : tr("pokemon.hp", name, pokemon.level, Math.round(health), pokemon.maxHealth);
        }
        if (health == 0) return summary + ". " + tr("pokemon.fainted");
        if (pokemon.maxShields > 0) summary += ". " + tr("battle.shields", pokemon.shields, pokemon.maxShields);
        if (pokemon.status > 0) {
            StatusType status = StatusType.getEffect(pokemon.status);
            if (status != null) summary += ". " + I18n.get(status.getTranslationKey());
        }
        return summary;
    }

    static void add(Set<String> lines, String text) {
        if (text != null && !text.trim().isEmpty()) lines.add(text.trim());
    }

    static String sentences(Iterable<String> lines) {
        StringBuilder text = new StringBuilder();
        for (String line : lines) {
            if (line.isEmpty()) continue;
            if (text.length() > 0) {
                if (".!?".indexOf(text.charAt(text.length() - 1)) < 0) text.append('.');
                text.append(' ');
            }
            text.append(line);
        }
        return text.toString();
    }

    static String tr(String key, Object... args) {
        return I18n.get("mcaccessibility_pixelmon." + key, args);
    }
}
