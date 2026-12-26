package com.github.lostcra.mcaccessibility.pixelmon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.resources.IPackNameDecorator;
import net.minecraft.resources.ResourcePack;
import net.minecraft.resources.ResourcePackInfo;
import net.minecraft.resources.ResourcePackList;
import net.minecraft.resources.ResourcePackType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.moddiscovery.ModFile;
import org.apache.logging.log4j.LogManager;

final class PixelmonRussianPack extends ResourcePack {
    private static final String NAME = "Pixelmon Russian translation compatibility";
    private static final String LANGUAGE_PATH = "lang/ru_ru.json";
    private static final String ASSET_PATH = "assets/pixelmon/" + LANGUAGE_PATH;
    private static final byte[] METADATA = ("{\"pack\":{\"pack_format\":6,\"description\":\"" + NAME + "\"}}")
            .getBytes(StandardCharsets.UTF_8);
    private static final Pattern NAMESPACED_KEY = Pattern.compile("^(item|block|entity)\\.pixelmon\\.");
    private static final Pattern PLACEHOLDER = Pattern.compile("%%|%(?:[0-9]+\\$)?[a-zA-Z]");
    private final byte[] translation;

    private PixelmonRussianPack(byte[] translation) {
        super(new File(NAME));
        this.translation = translation;
    }

    static void register(ResourcePackList packs) {
        try {
            ModFile pixelmon = ModList.get().getModFileById("pixelmon").getFile();
            JsonObject english = read(pixelmon.findResource("assets/pixelmon/lang/en_us.json"));
            JsonObject russian = read(pixelmon.findResource(ASSET_PATH));
            JsonObject aliases = aliases(english, russian, readBundled("item_fallback_ru.json"),
                    readBundled("translation_ru.json"));
            if (aliases.size() == 0) return;
            byte[] translation = aliases.toString().getBytes(StandardCharsets.UTF_8);
            packs.addPackFinder((accept, factory) -> {
                ResourcePackInfo pack = ResourcePackInfo.create("mcaccessibility_pixelmon_ru", true,
                        () -> new PixelmonRussianPack(translation), factory,
                        ResourcePackInfo.Priority.TOP, IPackNameDecorator.BUILT_IN);
                if (pack != null) accept.accept(pack);
            });
        } catch (IOException | RuntimeException error) {
            LogManager.getLogger(PixelmonAccess.ID).warn("Could not load Pixelmon Russian translation compatibility", error);
        }
    }

    private static JsonObject read(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        }
    }

    static JsonObject readBundled(String filename) {
        String path = "/assets/mcaccessibility_pixelmon/lang/" + filename;
        try (InputStream input = PixelmonRussianPack.class.getResourceAsStream(path)) {
            if (input != null) {
                try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                    return new JsonParser().parse(reader).getAsJsonObject();
                }
            }
        } catch (IOException | RuntimeException error) {
            LogManager.getLogger(PixelmonAccess.ID).warn("Could not load {}", path, error);
        }
        return new JsonObject();
    }

    static JsonObject aliases(JsonObject english, JsonObject russian, JsonObject items, JsonObject supplement) {
        JsonObject aliases = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : english.entrySet()) {
            String key = entry.getKey();
            String source = entry.getValue().getAsString();
            if (validTranslation(source, russian.get(key))) continue;
            JsonElement candidate = supplement.get(key);
            Matcher prefix = NAMESPACED_KEY.matcher(key);
            if (!validTranslation(source, candidate) && prefix.find()) {
                candidate = russian.get(prefix.group(1) + "." + key.substring(prefix.end()));
                if (!validTranslation(source, candidate)) candidate = items.get(key);
            }
            if (validTranslation(source, candidate)) aliases.add(key, candidate);
        }
        return aliases;
    }

    private static boolean validTranslation(String source, JsonElement candidate) {
        if (candidate == null || !candidate.isJsonPrimitive() || !candidate.getAsJsonPrimitive().isString()) return false;
        String translation = candidate.getAsString();
        return !translation.trim().isEmpty() && !source.equals(translation) && matchingPlaceholders(source, translation);
    }

    private static boolean matchingPlaceholders(String source, String translation) {
        Matcher expected = PLACEHOLDER.matcher(source);
        Matcher actual = PLACEHOLDER.matcher(translation);
        while (expected.find()) {
            if (!actual.find() || !expected.group().equals(actual.group())) return false;
        }
        return !actual.find();
    }

    @Override
    protected InputStream getResource(String path) throws IOException {
        if ("pack.mcmeta".equals(path)) return new ByteArrayInputStream(METADATA);
        if (ASSET_PATH.equals(path)) return new ByteArrayInputStream(translation);
        throw new FileNotFoundException(path);
    }

    @Override
    protected boolean hasResource(String path) {
        return "pack.mcmeta".equals(path) || ASSET_PATH.equals(path);
    }

    @Override
    public Collection<ResourceLocation> getResources(ResourcePackType type, String namespace, String path, int depth,
                                                      Predicate<String> filter) {
        if (type == ResourcePackType.CLIENT_RESOURCES && "pixelmon".equals(namespace)
                && ("lang".equals(path) || path.isEmpty() && depth > 0) && filter.test("ru_ru.json")) {
            return Collections.singletonList(new ResourceLocation(namespace, LANGUAGE_PATH));
        }
        return Collections.emptyList();
    }

    @Override
    public Set<String> getNamespaces(ResourcePackType type) {
        return type == ResourcePackType.CLIENT_RESOURCES ? Collections.singleton("pixelmon") : Collections.emptySet();
    }

    @Override
    public void close() {}
}
