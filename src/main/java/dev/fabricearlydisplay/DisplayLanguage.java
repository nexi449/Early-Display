package dev.fabricearlydisplay;

import org.slf4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

final class DisplayLanguage {
    private static final String DEFAULT_LOCALE = "en_us";
    private static final Map<String, String> ENGLISH = Map.ofEntries(
            Map.entry("ram", "RAM"),
            Map.entry("cpu", "CPU"),
            Map.entry("waiting", "WAITING FOR LOADING INFO"),
            Map.entry("starting", "STARTING MINECRAFT"),
            Map.entry("preparing", "PREPARING MOD INITIALIZATION"),
            Map.entry("loading_common", "LOADING COMMON MODS"),
            Map.entry("loading_client", "LOADING CLIENT MODS"),
            Map.entry("loading_mods", "LOADING MODS"),
            Map.entry("loading_phase", "LOADING PHASE"),
            Map.entry("minecraft", "MINECRAFT"),
            Map.entry("fabric_loader", "FABRIC LOADER")
    );
    private static final Map<String, String> LOADER_TASK_KEYS = Map.of(
            "STARTING MINECRAFT", "starting",
            "PREPARING MOD INITIALIZATION", "preparing",
            "LOADING COMMON MODS", "loading_common",
            "LOADING CLIENT MODS", "loading_client"
    );

    private final String locale;
    private final Map<String, String> translations;

    private DisplayLanguage(String locale, Map<String, String> translations) {
        this.locale = locale;
        this.translations = Map.copyOf(translations);
    }

    static DisplayLanguage load(Path gameDirectory, Logger logger) {
        String locale = readLocale(gameDirectory.resolve("options.txt"), logger);
        Map<String, String> translations = new HashMap<>(ENGLISH);
        if (!DEFAULT_LOCALE.equals(locale)) {
            loadTranslations(locale, translations, logger);
        }
        return new DisplayLanguage(locale, translations);
    }

    String locale() {
        return locale;
    }

    String text(String key) {
        return translations.getOrDefault(key, ENGLISH.getOrDefault(key, key));
    }

    String translateLoaderTask(String task) {
        for (Map.Entry<String, String> entry : LOADER_TASK_KEYS.entrySet()) {
            String englishTask = entry.getKey();
            if (task.equals(englishTask) || task.startsWith(englishTask + ":")) {
                return text(entry.getValue()) + task.substring(englishTask.length());
            }
        }
        return task;
    }

    private static String readLocale(Path optionsFile, Logger logger) {
        try {
            if (!Files.isRegularFile(optionsFile)) {
                return DEFAULT_LOCALE;
            }
            try (BufferedReader reader = Files.newBufferedReader(optionsFile, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("lang:")) {
                        String locale = line.substring("lang:".length()).trim().toLowerCase(Locale.ROOT);
                        if (locale.matches("[a-z]{2,3}_[a-z0-9]{2,8}")) {
                            return locale;
                        }
                        logger.warn("Ignoring invalid Minecraft language setting in {}", optionsFile);
                        return DEFAULT_LOCALE;
                    }
                }
            }
        } catch (IOException | SecurityException failure) {
            logger.warn("Could not read Minecraft language setting from {}; using English", optionsFile, failure);
        }
        return DEFAULT_LOCALE;
    }

    private static void loadTranslations(String locale, Map<String, String> translations, Logger logger) {
        String resource = "/assets/fabric_early_display/lang/" + locale + ".properties";
        try (InputStream input = DisplayLanguage.class.getResourceAsStream(resource)) {
            if (input == null) {
                logger.info("No Early Display translation for {}; using English labels", locale);
                return;
            }
            Properties values = new Properties();
            try (InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                values.load(reader);
            }
            for (String key : values.stringPropertyNames()) {
                translations.put(key, values.getProperty(key));
            }
        } catch (IOException | SecurityException failure) {
            logger.warn("Could not load Early Display translation for {}; using English labels", locale, failure);
        }
    }
}
