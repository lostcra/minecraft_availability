package com.github.lostcra.mcaccessibility.pixelmon;

import com.pixelmonmod.tcg.api.card.ImmutableCard;
import com.pixelmonmod.tcg.api.card.attack.CardAttack;
import com.pixelmonmod.tcg.client.gui.CardScreen;
import com.pixelmonmod.tcg.duel.state.CommonCardState;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.resources.I18n;

final class CardText {
    private static final Field CARD = NativeScreens.field(CardScreen.class, "card");

    private CardText() {}

    static String read(CardScreen screen) {
        CommonCardState card = NativeScreens.get(CARD, screen);
        return card == null ? NativeScreens.screenTitle(screen) : describe(card.getData());
    }

    static String describe(ImmutableCard card) {
        if (card == null) return PixelmonText.tr("empty");
        List<String> lines = new ArrayList<>();
        lines.add(card.getTranslatedName().getString());
        if (card.getHP() > 0) lines.add(PixelmonText.tr("card.hp", card.getHP()));
        addText(lines, card.getDescription());
        if (card.getAbility() != null) {
            lines.add(card.getAbility().getTranslatedName().getString());
            addText(lines, card.getAbility().getDescription());
        }
        if (card.getAttacks() != null) {
            for (CardAttack attack : card.getAttacks()) {
                if (attack == null) continue;
                lines.add(attack.getTranslatedName().getString());
                if (attack.getDamage() > 0) lines.add(PixelmonText.tr("card.damage", attack.getDamage()));
                addText(lines, attack.getText());
            }
        }
        return PixelmonText.sentences(lines);
    }

    private static void addText(List<String> lines, String key) {
        if (key == null || key.isEmpty()) return;
        String id = key.toLowerCase(Locale.ROOT);
        if (I18n.exists(id)) lines.add(I18n.get(id));
        else if (key.contains(" ")) lines.add(key);
    }
}
