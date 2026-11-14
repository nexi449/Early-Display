package dev.fabricearlydisplay.internal;

import dev.fabricearlydisplay.EarlyDisplayEntrypoint;
import dev.fabricearlydisplay.EarlyWindow;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.impl.FabricLoaderImpl;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class LoaderStartupBridge {
    private LoaderStartupBridge() {
    }

    public static void startClient(File runDir, Object gameInstance) {
        if (runDir == null) {
            runDir = new File(".");
        }

        FabricLoaderImpl loader = (FabricLoaderImpl) FabricLoader.getInstance();
        try {
            LoadingPhaseRegistry.reportLoaderPhase("PREPARING MOD INITIALIZATION");
            EarlyDisplayEntrypoint.LOGGER.info("Preparing Fabric mod initialization");
            loader.prepareModInit(runDir.toPath(), gameInstance);
            invokeWithStatus(loader, "main", ModInitializer.class, ModInitializer::onInitialize, "LOADING COMMON MODS");
            invokeWithStatus(
                    loader,
                    "client",
                    ClientModInitializer.class,
                    ClientModInitializer::onInitializeClient,
                    "LOADING CLIENT MODS"
            );
        } finally {
            LoadingPhaseRegistry.finishLoaderPhase();
            EarlyWindow.stop();
        }
    }

    private static <T> void invokeWithStatus(
            FabricLoaderImpl loader,
            String key,
            Class<T> type,
            Consumer<? super T> invoker,
            String stage
    ) {
        EarlyDisplayEntrypoint.LOGGER.info("Tracking Fabric entrypoint stage {}", stage);
        LoadingPhaseRegistry.reportLoaderPhase(stage);
        List<EntrypointContainer<T>> containers;
        try {
            containers = loader.getEntrypointContainers(key, type);
        } catch (RuntimeException failure) {
            EarlyDisplayEntrypoint.LOGGER.warn(
                    "Could not inspect {} entrypoints; continuing mod initialization without per-mod status",
                    stage.toLowerCase(),
                    failure
            );
            loader.invokeEntrypoints(key, type, invoker);
            return;
        }

        Set<String> stageMods = new LinkedHashSet<>();
        for (EntrypointContainer<T> container : containers) {
            stageMods.add(container.getProvider().getMetadata().getId());
        }
        List<String> modIds = new ArrayList<>(stageMods);
        int[] index = {0};
        loader.invokeEntrypoints(key, type, entrypoint -> {
            ActiveEntrypoint active = findCurrentMod(containers, index, entrypoint);
            if (active != null) {
                int modIndex = modIds.indexOf(active.modId()) + 1;
                LoadingPhaseRegistry.reportLoaderPhase(
                        stage + ": " + modIndex + "/" + modIds.size() + " " + active.modId(),
                        (double) modIndex / modIds.size()
                );
                EarlyDisplayEntrypoint.LOGGER.info(
                        "{}: {}/{} {}",
                        stage,
                        modIndex,
                        modIds.size(),
                        active.modId()
                );
            } else {
                EarlyDisplayEntrypoint.LOGGER.warn(
                        "Could not identify the active {} entrypoint; continuing initialization",
                        stage.toLowerCase()
                );
            }
            invoker.accept(entrypoint);
        });
    }

    private static <T> ActiveEntrypoint findCurrentMod(
            List<EntrypointContainer<T>> containers,
            int[] index,
            T activeEntrypoint
    ) {
        while (index[0] < containers.size()) {
            EntrypointContainer<T> container = containers.get(index[0]++);
            try {
                if (container.getEntrypoint() == activeEntrypoint) {
                    return new ActiveEntrypoint(container.getProvider().getMetadata().getId());
                }
            } catch (RuntimeException | LinkageError failure) {
                EarlyDisplayEntrypoint.LOGGER.warn(
                        "Could not inspect a {} entrypoint that Fabric Loader skipped",
                        container.getProvider().getMetadata().getId(),
                        failure
                );
            }
        }
        return null;
    }

    private record ActiveEntrypoint(String modId) {
    }
}
