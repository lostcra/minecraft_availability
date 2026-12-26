package com.github.lostcra.mcaccessibility.tts;

import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.config.CustomSynthesizerConfig;
import com.github.lostcra.mcaccessibility.config.SynthesizerFinder;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CustomCommandBackend implements SpeechBackend {
    private final CustomSynthesizerConfig config;
    private final List<Process> processes = new ArrayList<>();
    private List<String> cachedVoices = null;

    public CustomCommandBackend(CustomSynthesizerConfig config) {
        this.config = config;
    }

    // Split only the configured template. Narrated text and voice names are single arguments,
    // even when they contain spaces, quotes or literal strings such as "{volume}".
    static List<String> arguments(String pattern, String text, String voice, int rate, int volume,
                                  String punctuation, String capitals) {
        String template = pattern.replace("{punct}", punctuation).replace("{capitals}", capitals)
                .replace("{rate}", String.valueOf(rate)).replace("{volume}", String.valueOf(volume));
        List<String> args = new ArrayList<>();
        StringBuilder token = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < template.length(); i++) {
            char ch = template.charAt(i);
            if (ch == '"') {
                quoted = !quoted;
            } else if (Character.isWhitespace(ch) && !quoted) {
                if (token.length() > 0) args.add(token.toString());
                token.setLength(0);
            } else if (template.startsWith("{text}", i)) {
                token.append(text);
                i += 5;
            } else if (template.startsWith("{voice}", i)) {
                token.append(voice);
                i += 6;
            } else {
                token.append(ch);
            }
        }
        if (token.length() > 0) args.add(token.toString());
        return args;
    }

    public static boolean isInstaller(String path) {
        if (path == null || path.trim().isEmpty()) return false;
        String lower = new File(path).getName().toLowerCase(java.util.Locale.ROOT);
        return lower.contains("setup")
                || lower.contains("install")
                || lower.contains("wizard")
                || lower.contains("unins");
    }

    public static File findEspeakDataDir(File exe) {
        if (exe == null) return null;
        File parent = exe.getParentFile();
        if (parent == null) return null;
        File ngData = new File(parent, "espeak-ng-data");
        if (ngData.exists() && ngData.isDirectory()) return parent;
        File espeakData = new File(parent, "espeak-data");
        if (espeakData.exists() && espeakData.isDirectory()) return parent;
        return null;
    }

    public boolean isEspeak() {
        if (config == null || config.getExecutablePath() == null) return false;
        return config.getExecutablePath().toLowerCase(java.util.Locale.ROOT).contains("espeak");
    }

    @Override
    public String getId() {
        return "CUSTOM_" + config.getId();
    }

    @Override
    public String getName() {
        return config.getName() != null ? config.getName() : "Custom (" + config.getId() + ")";
    }

    public CustomSynthesizerConfig getConfig() {
        return config;
    }

    @Override
    public synchronized void speak(String text, boolean interrupt, int volume, int rate, String voice) {
        if (!isAvailable()) return;

        if (interrupt) {
            stop();
        }

        try {
            File exe = new File(config.getExecutablePath());
            if (exe.isDirectory()) {
                File resolved = SynthesizerFinder.resolveExecutable(exe);
                if (resolved != null) {
                    exe = resolved;
                }
            }
            List<String> cmd = new ArrayList<>();
            cmd.add(exe.getAbsolutePath());

            AccessibilityConfig accConfig = AccessibilityConfig.get();
            boolean isEspeak = isEspeak();

            File dataDir = findEspeakDataDir(exe);
            if (isEspeak && dataDir != null) {
                boolean hasPath = (config.getArgsPattern() != null && config.getArgsPattern().contains("--path"));
                if (!hasPath) {
                    cmd.add("--path=" + dataDir.getAbsolutePath());
                }
            }

            String rawArgs = config.getArgsPattern();
            if (rawArgs != null && !rawArgs.trim().isEmpty()) {
                String punctArg = "";
                if ("ALL".equalsIgnoreCase(accConfig.getPunctuationMode())) {
                    punctArg = "--punct";
                } else if ("SOME".equalsIgnoreCase(accConfig.getPunctuationMode())) {
                    punctArg = "--punct=\".,?!:;\"";
                }

                String capArg = "";
                if ("WORD".equalsIgnoreCase(accConfig.getCapitalMode())) {
                    capArg = "-k 2";
                } else if ("PITCH".equalsIgnoreCase(accConfig.getCapitalMode())) {
                    capArg = "-k 20";
                } else if ("BEEP".equalsIgnoreCase(accConfig.getCapitalMode())) {
                    capArg = "-k 1";
                }

                String selectedVoice = voice != null && !voice.equalsIgnoreCase("Default") ? voice : (isEspeak ? "ru" : "");
                cmd.addAll(arguments(rawArgs, text, selectedVoice, rate, volume, punctArg, capArg));
            } else if (isEspeak) {
                // Optimal default configuration for eSpeak
                cmd.add("-v");
                cmd.add(voice != null && !voice.equalsIgnoreCase("Default") ? voice : "ru");
                cmd.add("-b");
                cmd.add("1"); // UTF-8 input

                int wpm = 175 + (rate * 15);
                cmd.add("-s");
                cmd.add(String.valueOf(Math.max(80, Math.min(450, wpm))));

                int amp = Math.max(0, Math.min(200, volume * 2));
                cmd.add("-a");
                cmd.add(String.valueOf(amp));

                if ("ALL".equalsIgnoreCase(accConfig.getPunctuationMode())) {
                    cmd.add("--punct");
                } else if ("SOME".equalsIgnoreCase(accConfig.getPunctuationMode())) {
                    cmd.add("--punct=.,?!:;");
                }

                if ("WORD".equalsIgnoreCase(accConfig.getCapitalMode())) {
                    cmd.add("-k");
                    cmd.add("2");
                } else if ("PITCH".equalsIgnoreCase(accConfig.getCapitalMode())) {
                    cmd.add("-k");
                    cmd.add("20");
                } else if ("BEEP".equalsIgnoreCase(accConfig.getCapitalMode())) {
                    cmd.add("-k");
                    cmd.add("1");
                }

                if (!config.isUseStdin()) {
                    cmd.add(text);
                }
            } else if (!config.isUseStdin()) {
                cmd.add(text);
            }

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(exe.getParentFile());
            File discard = new File(AccessibilityConfig.isWindows() ? "NUL" : "/dev/null");
            pb.redirectOutput(discard);
            pb.redirectError(discard);

            Process p = pb.start();
            processes.removeIf(process -> !process.isAlive());
            processes.add(p);

            if (config.isUseStdin()) {
                try (OutputStream os = p.getOutputStream()) {
                    os.write(text.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }
            }

        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    @Override
    public synchronized void stop() {
        for (Process process : processes) {
            if (process.isAlive()) {
                try {
                    process.destroyForcibly();
                } catch (RuntimeException ignored) {}
            }
        }
        processes.clear();
    }

    @Override
    public synchronized List<String> getAvailableVoices() {
        if (cachedVoices != null) {
            return cachedVoices;
        }
        List<String> list = new ArrayList<>();
        list.add("Default");

        if (isEspeak() && isAvailable()) {
            try {
                File exe = new File(config.getExecutablePath());
                if (exe.isDirectory()) {
                    File resolved = SynthesizerFinder.resolveExecutable(exe);
                    if (resolved != null) {
                        exe = resolved;
                    }
                }
                List<String> voiceCmd = new ArrayList<>();
                voiceCmd.add(exe.getAbsolutePath());
                File dataDir = findEspeakDataDir(exe);
                if (dataDir != null) {
                    voiceCmd.add("--path=" + dataDir.getAbsolutePath());
                }
                voiceCmd.add("--voices");
                ProcessBuilder pb = new ProcessBuilder(voiceCmd);
                if (exe.getParentFile() != null) {
                    pb.directory(exe.getParentFile());
                }
                pb.redirectErrorStream(true);
                Process p = pb.start();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    boolean headerPassed = false;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (line.startsWith("Pty") || line.contains("VoiceName")) {
                            headerPassed = true;
                            continue;
                        }
                        if (headerPassed && !line.isEmpty()) {
                            String[] parts = line.split("\\s+");
                            if (parts.length >= 4) {
                                String lang = parts[1];
                                if (!list.contains(lang)) {
                                    list.add(lang);
                                }
                            }
                        }
                    }
                }
                p.waitFor();
            } catch (Throwable ignored) {}
        }

        cachedVoices = list;
        return cachedVoices;
    }

    @Override
    public boolean isAvailable() {
        if (config == null || config.getExecutablePath() == null) return false;
        if (isInstaller(config.getExecutablePath())) return false;
        File f = new File(config.getExecutablePath());
        if (f.isDirectory()) {
            File resolved = SynthesizerFinder.resolveExecutable(f);
            return resolved != null && resolved.exists() && resolved.isFile();
        }
        return f.exists() && f.isFile();
    }
}
