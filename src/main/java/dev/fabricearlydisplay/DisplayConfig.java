package dev.fabricearlydisplay;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

record DisplayConfig(
        boolean enabled,
        boolean mascotAnimation,
        double animationSpeed,
        int backgroundColor,
        boolean memoryInformation,
        boolean loadingInformation,
        boolean reducedAnimation,
        boolean promotionsEnabled
) {
    private static final String FILE_NAME = "early-display.properties";
    private static final String LEGACY_FILE_NAME = "fabric-early-display.properties";
    private static final int DEFAULT_BACKGROUND = 0xF3313D;

    static DisplayConfig load(Logger logger) {
        Path configDirectory = FabricLoader.getInstance().getConfigDir();
        Path path = configDirectory.resolve(FILE_NAME);
        Path legacyPath = configDirectory.resolve(LEGACY_FILE_NAME);
        Properties values = new Properties();
        try {
            Files.createDirectories(path.getParent());
            Path source = Files.isRegularFile(path) ? path : legacyPath;
            if (Files.isRegularFile(source)) {
                try (InputStream input = Files.newInputStream(source)) {
                    values.load(input);
                }
                if (source.equals(legacyPath)) {
                    logger.info("Migrating settings from {} to {}", legacyPath, path);
                }
            }
        } catch (IOException exception) {
            logger.error("Could not read early display configuration at {}", path, exception);
        }

        DisplayConfig config = new DisplayConfig(
                bool(values, "enabled", true, logger),
                bool(values, "mascot_animation", true, logger),
                speed(values, logger),
                color(values, logger),
                bool(values, "memory_information", true, logger),
                bool(values, "loading_information", true, logger),
                bool(values, "reduced_animation", false, logger),
                bool(values, "promotions_enabled", true, logger)
        );
        config.save(path, logger);
        return config;
    }

    private void save(Path path, Logger logger) {
        Properties values = new Properties();
        values.setProperty("enabled", Boolean.toString(enabled));
        values.setProperty("mascot_animation", Boolean.toString(mascotAnimation));
        values.setProperty("animation_speed", Double.toString(animationSpeed));
        values.setProperty("background_color", String.format("%06X", backgroundColor));
        values.setProperty("memory_information", Boolean.toString(memoryInformation));
        values.setProperty("loading_information", Boolean.toString(loadingInformation));
        values.setProperty("reduced_animation", Boolean.toString(reducedAnimation));
        values.setProperty("promotions_enabled", Boolean.toString(promotionsEnabled));
        try (OutputStream output = Files.newOutputStream(path)) {
            values.store(output, "Early Display settings");
        } catch (IOException exception) {
            logger.error("Could not save early display configuration at {}", path, exception);
        }
    }

    private static boolean bool(Properties values, String key, boolean fallback, Logger logger) {
        String value = values.getProperty(key);
        if (value == null) {
            return fallback;
        }
        if (value.trim().equalsIgnoreCase("true")) {
            return true;
        }
        if (value.trim().equalsIgnoreCase("false")) {
            return false;
        }
        logger.warn("Invalid '{}' value in early display configuration; using {}", key, fallback);
        return fallback;
    }

    private static double speed(Properties values, Logger logger) {
        String value = values.getProperty("animation_speed");
        if (value == null) {
            return 1.0;
        }
        try {
            double speed = Double.parseDouble(value.trim());
            if (Double.isFinite(speed) && speed >= 0.1 && speed <= 4.0) {
                return speed;
            }
        } catch (NumberFormatException ignored) {
            // Report the invalid setting below and use the documented default.
        }
        logger.warn("Invalid 'animation_speed' value; using 1.0");
        return 1.0;
    }

    private static int color(Properties values, Logger logger) {
        String value = values.getProperty("background_color");
        if (value == null) {
            return DEFAULT_BACKGROUND;
        }
        String normalized = value.trim().replace("#", "");
        try {
            if (normalized.length() == 6) {
                return Integer.parseInt(normalized, 16);
            }
        } catch (NumberFormatException ignored) {
            // Report the invalid setting below and use the documented default.
        }
        logger.warn("Invalid 'background_color' value; using F3313D");
        return DEFAULT_BACKGROUND;
    }
}
