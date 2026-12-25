
package dev.fabricearlydisplay.internal;

import dev.fabricearlydisplay.api.EarlyDisplay;
import dev.fabricearlydisplay.api.LoadingPhase;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoadingPhaseRegistryTest {
    @Test
    void reportsAndClearsPhaseProgress() {
        try (LoadingPhase phase = EarlyDisplay.registerPhase("test:phase", "Starting")) {
            assertEquals("test:phase", phase.id());
            assertTrue(phase.progress().isEmpty());

            phase.update("Halfway", 0.5);

            assertEquals("Halfway", phase.message());
            assertEquals(0.5, phase.progress().orElseThrow());
            assertEquals("test:phase", LoadingPhaseRegistry.current().orElseThrow().id());
        }

        assertTrue(LoadingPhaseRegistry.current().isEmpty());
    }

    @Test
    void rejectsInvalidProgressAndClosedUpdates() {
        LoadingPhase phase = EarlyDisplay.registerPhase("test:invalid", "Starting");
        assertThrows(IllegalArgumentException.class, () -> phase.update("Bad", Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> phase.update("Bad", 1, 0));
        assertThrows(IllegalArgumentException.class, () -> phase.update("Bad", -1, 10));
        assertThrows(IllegalArgumentException.class, () -> phase.update("Bad", 11, 10));
        phase.close();
        assertThrows(IllegalStateException.class, () -> phase.update("Closed"));
        assertFalse(phase.progress().isPresent());
    }

    @Test
    void reportsProgressFromCompletedWorkCounts() {
        try (LoadingPhase phase = EarlyDisplay.registerPhase("test:counted", "Preparing")) {
            phase.update("Registering assets", 3, 4);

            assertEquals("Registering assets", phase.message());
            assertEquals(0.75, phase.progress().orElseThrow());

            phase.update("Finished", 4, 4);
            assertEquals(1.0, phase.progress().orElseThrow());
        }
    }

    @Test
    void reportsAndFinishesFabricLoaderEntrypoints() {
        try {
            LoadingPhaseRegistry.reportLoaderPhase("PREPARING MOD INITIALIZATION");
            assertEquals(
                    "PREPARING MOD INITIALIZATION",
                    LoadingPhaseRegistry.current().orElseThrow().message()
            );

            LoadingPhaseRegistry.reportLoaderPhase("LOADING CLIENT MODS: 2/4 example", 0.5);
            assertEquals(
                    "LOADING CLIENT MODS: 2/4 example",
                    LoadingPhaseRegistry.current().orElseThrow().message()
            );
            assertEquals(0.5, LoadingPhaseRegistry.current().orElseThrow().progress());
            org.junit.jupiter.api.Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> LoadingPhaseRegistry.reportLoaderPhase("INVALID", 2.0)
            );
        } finally {
            LoadingPhaseRegistry.finishLoaderPhase();
        }

        assertTrue(LoadingPhaseRegistry.current().isEmpty());
    }

    @Test
    void copiesAndValidatesOptionalPngIcons() throws IOException {
        byte[] source = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/rS8AAAAASUVORK5CYII="
        );
        assertTrue(ImageIO.read(new ByteArrayInputStream(source)) != null);
        try (LoadingPhase phase = EarlyDisplay.registerPhase("test:icon", "Icon", source)) {
            source[0] = 0;
            byte[] returned = phase.iconPng().orElseThrow();
            assertEquals((byte) 0x89, returned[0]);
            returned[0] = 0;
            assertEquals((byte) 0x89, phase.iconPng().orElseThrow()[0]);
        }

        assertThrows(
                IllegalArgumentException.class,
                () -> EarlyDisplay.registerPhase("test:bad-icon", "Bad", new byte[]{1, 2, 3})
        );
    }
}
