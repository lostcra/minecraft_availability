package com.github.lostcra.mcaccessibility.pixelmon;

import com.pixelmonmod.pixelmon.api.pokedex.PokedexRegistrationStatus;
import com.pixelmonmod.pixelmon.api.pokemon.species.Species;
import com.pixelmonmod.pixelmon.client.gui.pokedex.PokedexScreen;
import com.pixelmonmod.pixelmon.client.storage.ClientStorageManager;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resources.I18n;
import org.lwjgl.glfw.GLFW;

final class DexNavigation {
    private static final Field CURRENT = NativeScreens.field(PokedexScreen.class, "currentPokemon");
    private static final Field ENTRIES = NativeScreens.field(PokedexScreen.class, "pokemon");
    private static final Field SEARCH = NativeScreens.field(PokedexScreen.class, "searchBar");

    private DexNavigation() {}

    static boolean key(PokedexScreen screen, int key) {
        TextFieldWidget search = NativeScreens.get(SEARCH, screen);
        if (search != null && search.isFocused()) return false;
        if (key == GLFW.GLFW_KEY_F && search != null && search.visible && search.active) {
            screen.setFocused(search);
            search.setFocus(true);
            return true;
        }
        if (key == GLFW.GLFW_KEY_R) {
            PixelmonText.say(read(screen, true), true);
            return true;
        }
        int delta;
        switch (key) {
            case GLFW.GLFW_KEY_LEFT: delta = -1; break;
            case GLFW.GLFW_KEY_RIGHT: delta = 1; break;
            case GLFW.GLFW_KEY_UP: delta = -7; break;
            case GLFW.GLFW_KEY_DOWN: delta = 7; break;
            case GLFW.GLFW_KEY_PAGE_UP: delta = -35; break;
            case GLFW.GLFW_KEY_PAGE_DOWN: delta = 35; break;
            case GLFW.GLFW_KEY_HOME: delta = Integer.MIN_VALUE; break;
            case GLFW.GLFW_KEY_END: delta = Integer.MAX_VALUE; break;
            default: return false;
        }
        List<Species> entries = NativeScreens.get(ENTRIES, screen);
        if (entries == null || entries.isEmpty() || ClientStorageManager.pokedex == null) {
            PixelmonText.say(PixelmonText.tr("empty"), true);
            return true;
        }
        Species current = NativeScreens.get(CURRENT, screen);
        int start = entries.indexOf(current);
        int index = (int) Math.max(0, Math.min(entries.size() - 1L, (long) start + delta));
        int step = key == GLFW.GLFW_KEY_HOME ? 1 : key == GLFW.GLFW_KEY_END ? -1 : Integer.signum(delta);
        // Keep the native filter and never reveal an unregistered species.
        while (index >= 0 && index < entries.size()) {
            Species entry = entries.get(index);
            if (entry != null && ClientStorageManager.pokedex.isRegistered(entry)) {
                if (entry != current) {
                    screen.setCurrentPokemon(entry);
                    screen.generatePokemonList();
                }
                break;
            }
            index += step;
        }
        PixelmonText.say(read(screen, false), true);
        return true;
    }

    static String read(PokedexScreen screen, boolean details) {
        Species species = NativeScreens.get(CURRENT, screen);
        if (species == null || ClientStorageManager.pokedex == null || !ClientStorageManager.pokedex.isRegistered(species)) {
            return PixelmonText.tr("dex.empty");
        }
        boolean caught = ClientStorageManager.pokedex.get(species.getDex()) == PokedexRegistrationStatus.CAUGHT;
        String text = PixelmonText.tr(caught ? "dex.caught" : "dex.seen", species.getDex(),
                species.getNameTranslation().getString());
        String key = "pixelmon." + species.getName().toLowerCase(Locale.ROOT) + ".description";
        return details && caught && I18n.exists(key) ? text + ". " + I18n.get(key) : text;
    }
}
