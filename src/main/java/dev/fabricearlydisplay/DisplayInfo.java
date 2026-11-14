package dev.fabricearlydisplay;

record DisplayInfo(
        String minecraftVersion,
        String loaderVersion
) {
    DisplayInfo {
        minecraftVersion = safe(minecraftVersion);
        loaderVersion = safe(loaderVersion);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
