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
import java.util.Locale;
import java.util.zip.ZipFile;

public final class AddonInstaller {
    public static final String PIXELMON_URL =
            "https://raw.githubusercontent.com/lostcra/minecraft_availability/11d87f897f1053cd50855dd51e4ac4c00ed8b774/1.16.5/minecraft_availability-pixelmon-1.16.5-1.0.0-dev.6.jar";

    public enum Loader {
        FABRIC("fabric.mod.json"), FORGE("META-INF/mods.toml");

        private final String descriptor;

        Loader(String descriptor) {
            this.descriptor = descriptor;
        }
    }

    private AddonInstaller() {}

    public static String install(Path gameDirectory, Loader loader, String input) throws IOException {
        String source = input.trim();
        if (source.isEmpty()) throw new IOException("Enter a JAR path or HTTPS URL");
        boolean remote = source.regionMatches(true, 0, "https://", 0, 8);
        Path file = remote ? null : Paths.get(source);
        URI uri = remote ? URI.create(source) : null;
        String filename = remote ? filename(Paths.get(uri.getPath())) : filename(file);
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".jar")) throw new IOException("Expected a JAR file");
        Path mods = Files.createDirectories(gameDirectory.resolve("mods"));
        Path destination = mods.resolve(filename);
        if (Files.exists(destination)) throw new FileAlreadyExistsException(filename);
        Path staged = Files.createTempFile(mods, ".mcavailability-", ".part");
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
            try (ZipFile jar = new ZipFile(staged.toFile())) {
                if (jar.getEntry(loader.descriptor) == null) throw new IOException("The JAR is for a different loader");
            }
            Files.move(staged, destination);
            return filename;
        } finally {
            Files.deleteIfExists(staged);
        }
    }

    private static String filename(Path path) throws IOException {
        Path name = path.getFileName();
        if (name == null || name.toString().chars().anyMatch(c -> c < 32 || "\\/:*?\"<>|".indexOf(c) >= 0)) {
            throw new IOException("Invalid JAR filename");
        }
        return name.toString();
    }
}
