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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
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
    private static final String DOWNLOADS =
            "https://raw.githubusercontent.com/lostcra/minecraft_availability/refs/heads/codex/dev/addons/downloads/";
    private static final String JEI_VERSION = "1.2.1-dev.1";
    private static final String PIXELMON_VERSION = "0.3.0-dev.1";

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
        return install(gameDirectory, loader, input, null);
    }

    public static synchronized String installJei(Path gameDirectory, Loader loader) throws IOException {
        String minecraft = loader == Loader.FABRIC ? "26.3" : "1.16.5";
        return install(gameDirectory, loader, DOWNLOADS +
                "minecraft_availability-jei-" + minecraft + "-" + (loader == Loader.FABRIC ? JEI_VERSION : "0.3.0-dev.1") + ".jar", "mcaccessibility_jei");
    }

    public static synchronized String installPixelmon(Path gameDirectory) throws IOException {
        return install(gameDirectory, Loader.FORGE, DOWNLOADS +
                "minecraft_availability-pixelmon-1.16.5-" + PIXELMON_VERSION + ".jar", "mcaccessibility_pixelmon");
    }

    private static String install(Path gameDirectory, Loader loader, String input, String presetId) throws IOException {
        boolean updatePreset = presetId != null;
        Set<String> expected = Collections.singleton(presetId);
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
        if (Files.exists(destination)) {
            if (updatePreset && modIds(destination, loader).equals(expected)) {
                pruneBackups(mods, loader, expected);
                return filename;
            }
            throw new FileAlreadyExistsException(filename);
        }
        boolean alreadyStored = file != null && Files.exists(stored) && Files.isSameFile(file, stored);
        boolean reuseDownload = updatePreset && Files.exists(stored);
        if (!alreadyStored && !reuseDownload && Files.exists(stored)) throw new FileAlreadyExistsException(stored.toString());
        Path staged = Files.createTempFile(addons, ".mcavailability-", ".part");
        try {
            if (reuseDownload) {
                Files.copy(stored, staged, StandardCopyOption.REPLACE_EXISTING);
            } else if (remote) {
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
            if (updatePreset && !ids.equals(expected)) {
                throw new IOException("Expected add-on " + presetId);
            }
            List<Path> previous = new ArrayList<>();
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
                    if (installed.stream().noneMatch(ids::contains)) continue;
                    if (!updatePreset || !installed.equals(ids)) throw new FileAlreadyExistsException(other.getFileName().toString());
                    previous.add(other);
                }
            }
            // Both supported loaders scan the top-level mods directory. Keep an installable copy in addon/.
            Path active = Files.createTempFile(mods, ".mcavailability-", ".part");
            boolean storedNow = false;
            List<Path> disabled = new ArrayList<>();
            try {
                if (!alreadyStored && !reuseDownload) {
                    Files.move(staged, stored);
                    storedNow = true;
                }
                Files.copy(stored, active, StandardCopyOption.REPLACE_EXISTING);
                for (Path other : previous) {
                    Files.move(other, disabledPath(other));
                    disabled.add(other);
                }
                Files.move(active, destination);
            } catch (IOException error) {
                for (Path other : disabled) {
                    try {
                        Files.move(disabledPath(other), other);
                    } catch (IOException rollback) {
                        error.addSuppressed(rollback);
                    }
                }
                if (storedNow) Files.deleteIfExists(stored);
                throw error;
            } finally {
                Files.deleteIfExists(active);
            }
            if (updatePreset) pruneBackups(mods, loader, expected);
            return filename;
        } finally {
            Files.deleteIfExists(staged);
        }
    }

    private static void pruneBackups(Path mods, Loader loader, Set<String> expected) {
        try (Stream<Path> entries = Files.list(mods)) {
            List<Path> backups = entries.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".jar.disabled"))
                    .filter(path -> {
                        try {
                            return modIds(path, loader).equals(expected);
                        } catch (IOException | RuntimeException ignored) {
                            return false;
                        }
                    })
                    .sorted(Comparator.comparingLong((Path path) -> path.toFile().lastModified()).reversed())
                    .collect(Collectors.toList());
            for (int i = 2; i < backups.size(); i++) Files.deleteIfExists(backups.get(i));
        } catch (IOException ignored) {
            // The new JAR is already installed. An old backup may still be locked by the loader.
        }
    }

    private static Path disabledPath(Path jar) {
        return jar.resolveSibling(jar.getFileName() + ".disabled");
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
