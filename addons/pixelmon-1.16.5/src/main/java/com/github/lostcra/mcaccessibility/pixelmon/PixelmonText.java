package com.github.lostcra.mcaccessibility.pixelmon;

import com.github.lostcra.mcaccessibility.forge.ForgeSpeech;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.pokemon.Element;
import com.pixelmonmod.pixelmon.api.pokemon.ability.Ability;
import com.pixelmonmod.pixelmon.api.pokemon.stats.BattleStatsType;
import com.pixelmonmod.pixelmon.api.config.PixelmonServerConfig;
import com.pixelmonmod.pixelmon.battles.attacks.Attack;
import com.pixelmonmod.pixelmon.battles.attacks.ImmutableAttack;
import com.pixelmonmod.pixelmon.battles.status.StatusType;
import com.pixelmonmod.pixelmon.client.gui.battles.PixelmonClientData;
import com.pixelmonmod.pixelmon.items.PixelmonItem;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.item.ItemStack;

final class PixelmonText {
    private PixelmonText() {}

    static boolean enabled() { return ForgeSpeech.enabled(); }
    static void say(String text, boolean interrupt) { ForgeSpeech.say(text, interrupt); }
    static String item(ItemStack stack) { return ForgeSpeech.item(stack); }

    static void expandItemDescription(ItemStack stack, Set<String> details) {
        if (!(stack.getItem() instanceof PixelmonItem)) return;
        String text = ((PixelmonItem) stack.getItem()).getTooltipText(stack);
        if (text == null || text.trim().isEmpty()) return;
        details.removeIf(line -> I18n.get("gui.tooltip.collapsed").equals(TextFormatting.stripFormatting(line)));
        for (String line : text.split("\\r?\\n")) add(details, TextFormatting.stripFormatting(line));
    }

    static String pokemon(Pokemon pokemon, boolean details) {
        return pokemon(pokemon, details, details);
    }

    static String pokemonProfile(Pokemon pokemon) {
        return pokemon(pokemon, true, false);
    }

    private static String pokemon(Pokemon pokemon, boolean details, boolean moves) {
        if (pokemon == null) return tr("empty");
        String name = pokemon.getFormattedDisplayName().getString();
        if (pokemon.isEgg()) return name;
        List<String> info = new ArrayList<>();
        info.add(tr("pokemon.hp", name, pokemon.getPokemonLevel(), pokemon.getHealth(), pokemon.getMaxHealth()));
        if (pokemon.isFainted()) info.add(tr("pokemon.fainted"));
        if (details) {
            List<String> types = new ArrayList<>();
            for (Element type : pokemon.getForm().getTypes()) types.add(I18n.get(type.getTranslationKey()));
            if (!types.isEmpty()) info.add(tr("pokemon.types", String.join(", ", types)));
            if (pokemon.getGender() != null) info.add(I18n.get(pokemon.getGender().getTranslationKey()));
            if (pokemon.getGrowth() != null) info.add(tr("pokemon.growth", I18n.get(pokemon.getGrowth().getTranslationKey())));
            if (pokemon.getBall() != null) info.add(tr("pokemon.ball", I18n.get(pokemon.getBall().getTranslationKey())));
            if (pokemon.getNature() != null) info.add(tr("pokemon.nature", I18n.get(pokemon.getNature().getTranslationKey())));
            info.add(tr("pokemon.progress", pokemon.getExperience(), pokemon.getFriendship()));
            if (pokemon.getPokemonLevel() < PixelmonServerConfig.maxLevel) {
                info.add(tr("pokemon.next_level", Math.max(0, pokemon.getExperienceToLevelUp() - pokemon.getExperience())));
            }
            if (pokemon.getOriginalTrainer() != null && !pokemon.getOriginalTrainer().trim().isEmpty()) {
                info.add(tr("pokemon.trainer", pokemon.getOriginalTrainer()));
            }
            Ability ability = pokemon.getAbility();
            if (ability != null) {
                String key = ability.getTranslationKey();
                String title = I18n.exists(key) ? I18n.get(key) : ability.getName();
                info.add(tr("pokemon.ability", title));
                if (I18n.exists(key + ".description")) info.add(I18n.get(key + ".description"));
            }
            if (moves) info.add(pokemonMoves(pokemon));
            info.add(tr("pokemon.held", item(pokemon.getHeldItem())));
        }
        return sentences(info);
    }

    static String pokemonMoves(Pokemon pokemon) {
        if (pokemon == null || pokemon.isEgg()) return tr("empty");
        List<String> moves = new ArrayList<>();
        for (Attack attack : pokemon.getMoveset()) {
            String text = move(attack);
            if (!text.isEmpty()) moves.add(text);
        }
        return moves.isEmpty() ? tr("pokemon.moves.empty") : sentences(moves);
    }

    static String pokemonStats(Pokemon pokemon) {
        if (pokemon == null || pokemon.isEgg()) return tr("empty");
        List<String> stats = new ArrayList<>();
        stats.add(tr("pokemon.stats", pokemon.getFormattedDisplayName().getString()));
        for (BattleStatsType stat : BattleStatsType.getEVIVStatValues()) {
            stats.add(tr("pokemon.stat", I18n.get(stat.getTranslationKey()), pokemon.getStats().get(stat),
                    pokemon.getIVs().getStat(stat), pokemon.getEVs().getStat(stat)));
        }
        return sentences(stats);
    }

    static String move(Attack attack) {
        if (attack == null || attack.getMove() == null) return "";
        ImmutableAttack move = attack.getMove();
        String name = I18n.exists(move.getTranslationKey()) ? I18n.get(move.getTranslationKey()) : move.getAttackName();
        List<String> details = new ArrayList<>();
        details.add(tr("move.pp", name, attack.pp, attack.getMaxPP()));
        describeMove(move, details);
        return sentences(details);
    }

    static String learnableMove(ImmutableAttack move) {
        List<String> details = new ArrayList<>();
        details.add(move.getLocalizedName());
        details.add(tr("move.base_pp", move.getPPBase()));
        describeMove(move, details);
        return sentences(details);
    }

    private static void describeMove(ImmutableAttack move, List<String> details) {
        if (move.getAttackType() != null) details.add(I18n.get(move.getAttackType().getTranslationKey()));
        if (move.getAttackCategory() != null) details.add(move.getAttackCategory().getLocalizedName());
        if (move.getBasePower() > 0) details.add(tr("move.power", move.getBasePower()));
        if (move.getAccuracy() > 0) details.add(tr("move.accuracy", move.getAccuracy()));
        if (I18n.exists(move.getDescriptionKey())) details.add(I18n.get(move.getDescriptionKey()));
    }

    static String combatant(PixelmonClientData pokemon, boolean opponent) {
        String name = pokemon.getDisplayName();
        if (pokemon.bossTier != null && pokemon.bossTier.isBoss()) {
            name = tr("pokemon.boss", name, pokemon.bossTier.getName());
        }
        double health = pokemon.health == null ? -1 : pokemon.health.get();
        String summary = tr("pokemon.level", name, pokemon.level);
        if (Double.isFinite(health) && health >= 0 && pokemon.maxHealth > 0) {
            summary = tr("pokemon.hp", name, pokemon.level, Math.round(health), pokemon.maxHealth);
            if (opponent) {
                summary += ". " + tr("pokemon.percent",
                        Math.max(0, Math.min(100, Math.round(100 * health / pokemon.maxHealth))));
            }
        } else summary += ". " + tr("battle.health.wait");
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
