package com.github.lostcra.mcaccessibility.addons;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipFile;
import java.nio.charset.StandardCharsets;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class AddonInstaller {
    public static final String PIXELMON_URL =
            "https://raw.githubusercontent.com/lostcra/minecraft_availability/98d23e4966535c92dc03a8b853de5d3700afcc70/1.16.5/minecraft_availability-pixelmon-1.16.5-1.0.0-dev.7.jar";

    public enum Loader {
        FABRIC("fabric.mod.json"), FORGE("META-INF/mods.toml");

        private final String descriptor;

        Loader(String descriptor) {
            this.descriptor = descriptor;
        }
    }

    private AddonInstaller() {}

    public static Path addonDirectory(Path gameDirectory) throws IOException {
        return Files.createDirectories(gameDirectory.resolve("mods").resolve("addon"));
    }

    public static synchronized String install(Path gameDirectory, Loader loader, String input) throws IOException {
        String source = input.trim();
        if (source.isEmpty()) throw new IOException("Enter a JAR path or HTTPS URL");
        boolean remote = source.regionMatches(true, 0, "https://", 0, 8);
        Path file = remote ? null : Paths.get(source);
        URI uri = remote ? URI.create(source) : null;
        String filename = remote ? filename(Paths.get(uri.getPath())) : filename(file);
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".jar")) throw new IOException("Expected a JAR file");
        Path addons = addonDirectory(gameDirectory);
        Path mods = addons.getParent();
        Path stored = addons.resolve(filename);
        Path destination = mods.resolve(filename);
        if (Files.exists(destination)) throw new FileAlreadyExistsException(filename);
        boolean alreadyStored = file != null && Files.exists(stored) && Files.isSameFile(file, stored);
        if (!alreadyStored && Files.exists(stored)) throw new FileAlreadyExistsException(stored.toString());
        Path staged = Files.createTempFile(addons, ".mcavailability-", ".part");
        try {
            if (remote) {
                URLConnection connection = uri.toURL().openConnection();
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                try (InputStream stream = connection.getInputStream()) {
                    if (!"https".equalsIgnoreCase(connection.getURL().getProtocol())) {
                        throw new IOException("The download redirected away from HTTPS");
                    }
                    Files.copy(stream, staged, StandardCopyOption.REPLACE_EXISTING);
                }
            } else {
                Files.copy(file, staged, StandardCopyOption.REPLACE_EXISTING);
            }
            Set<String> ids = modIds(staged, loader);
            if (ids.isEmpty()) throw new IOException("Expected a mod JAR for " + loader);
            try (Stream<Path> entries = Files.list(mods)) {
                for (Path other : entries.filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                        .collect(Collectors.toList())) {
                    Set<String> installed;
                    try {
                        installed = modIds(other, loader);
                    } catch (IOException | RuntimeException ignored) {
                        continue;
                    }
                    if (installed.stream().anyMatch(ids::contains)) throw new FileAlreadyExistsException(other.getFileName().toString());
                }
            }
            // Both supported loaders scan the top-level mods directory. Keep an installable copy in addon/.
            Path active = Files.createTempFile(mods, ".mcavailability-", ".part");
            boolean storedNow = false;
            try {
                if (!alreadyStored) {
                    Files.move(staged, stored);
                    storedNow = true;
                }
                Files.copy(stored, active, StandardCopyOption.REPLACE_EXISTING);
                Files.move(active, destination);
            } catch (IOException error) {
                if (storedNow) Files.deleteIfExists(stored);
                throw error;
            } finally {
                Files.deleteIfExists(active);
            }
            return filename;
        } finally {
            Files.deleteIfExists(staged);
        }
    }

    private static Set<String> modIds(Path archive, Loader loader) throws IOException {
        Set<String> ids = new HashSet<>();
        try (ZipFile jar = new ZipFile(archive.toFile())) {
            java.util.zip.ZipEntry entry = jar.getEntry(loader.descriptor);
            if (entry == null) return ids;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(jar.getInputStream(entry), StandardCharsets.UTF_8))) {
                if (loader == Loader.FABRIC) {
                    JsonObject metadata = new JsonParser().parse(reader).getAsJsonObject();
                    if (metadata.has("id")) ids.add(metadata.get("id").getAsString());
                } else {
                    Pattern id = Pattern.compile("^modId\\s*=\\s*['\"]([^'\"]+)['\"]");
                    boolean inMod = false;
                    for (String line; (line = reader.readLine()) != null;) {
                        String text = line.trim();
                        if (text.startsWith("[")) inMod = text.matches("\\[\\[mods]]\\s*(?:#.*)?");
                        Matcher matcher = id.matcher(text);
                        if (inMod && matcher.find()) ids.add(matcher.group(1));
                    }
                }
            }
        }
        return ids;
    }

    private static String filename(Path path) throws IOException {
        Path name = path.getFileName();
        if (name == null || name.toString().chars().anyMatch(c -> c < 32 || "\\/:*?\"<>|".indexOf(c) >= 0)) {
            throw new IOException("Invalid JAR filename");
        }
        return name.toString();
    }
}
