package dev.fabricearlydisplay;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import dev.fabricearlydisplay.internal.LoadingPhaseRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EarlyDisplayEntrypoint implements PreLaunchEntrypoint {
    public static final Logger LOGGER = LoggerFactory.getLogger("Early Display");

    @Override
    public void onPreLaunch() {
        DisplayConfig config = DisplayConfig.load(LOGGER);
        if (!config.enabled()) {
            return;
        }

        String minecraftVersion = FabricLoader.getInstance()
                .getModContainer("minecraft")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        String loaderVersion = FabricLoader.getInstance()
                .getModContainer("fabricloader")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        DisplayLanguage language = DisplayLanguage.load(FabricLoader.getInstance().getGameDir(), LOGGER);
        LoadingPhaseRegistry.reportLoaderPhase("STARTING MINECRAFT");
        LOGGER.info("Starting early display for Minecraft {} with Fabric Loader {}", minecraftVersion, loaderVersion);
        try {
            EarlyWindow.start(config, new DisplayInfo(
                    minecraftVersion,
                    loaderVersion,
                    language
            ));
        } catch (RuntimeException | LinkageError failure) {
            LoadingPhaseRegistry.finishLoaderPhase();
            LOGGER.error("Early display could not start; continuing Minecraft startup without it", failure);
        }
    }
}
