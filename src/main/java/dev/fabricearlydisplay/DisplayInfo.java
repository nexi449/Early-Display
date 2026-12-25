package dev.fabricearlydisplay;

import java.util.Objects;

record DisplayInfo(
        String minecraftVersion,
        String loaderVersion,
        DisplayLanguage language
) {
    DisplayInfo {
        minecraftVersion = safe(minecraftVersion);
        loaderVersion = safe(loaderVersion);
        language = Objects.requireNonNull(language, "language");
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
