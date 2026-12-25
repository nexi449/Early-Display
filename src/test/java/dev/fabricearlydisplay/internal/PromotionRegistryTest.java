package dev.fabricearlydisplay.internal;

import dev.fabricearlydisplay.api.EarlyDisplay;
import dev.fabricearlydisplay.api.PromotionHandle;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromotionRegistryTest {
    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/rS8AAAAASUVORK5CYII="
    );

    @Test
    void registersCopiesAndRemovesPromotion() {
        byte[] source = PNG.clone();
        try (PromotionHandle promotion = EarlyDisplay.registerPromotion(
                "test:promotion",
                "TEST MOD",
                "A short description",
                "https://example.com/project",
                source
        )) {
            assertEquals("test:promotion", promotion.id());
            source[0] = 0;

            PromotionRegistry.PromotionSnapshot snapshot = PromotionRegistry.snapshot().stream()
                    .filter(entry -> entry.id().equals(promotion.id()))
                    .findFirst()
                    .orElseThrow();
            assertEquals("TEST MOD", snapshot.title());
            assertEquals("A short description", snapshot.description());
            assertEquals("https://example.com/project", snapshot.url());
            assertNotNull(snapshot.iconPng());
            assertEquals((byte) 0x89, snapshot.iconPng()[0]);

            byte[] returnedIcon = snapshot.iconPng();
            returnedIcon[0] = 0;
            assertEquals((byte) 0x89, snapshot.iconPng()[0]);
            assertThrows(
                    IllegalArgumentException.class,
                    () -> EarlyDisplay.registerPromotion(
                            "test:promotion",
                            "DUPLICATE",
                            "",
                            "https://example.com/duplicate"
                    )
            );
        }

        assertTrue(PromotionRegistry.snapshot().stream().noneMatch(entry -> entry.id().equals("test:promotion")));
    }

    @Test
    void rejectsUnsafePromotionUrls() {
        assertThrows(
                IllegalArgumentException.class,
                () -> EarlyDisplay.registerPromotion(
                        "test:javascript",
                        "TEST",
                        "",
                        "javascript:alert(1)"
                )
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> EarlyDisplay.registerPromotion(
                        "test:file",
                        "TEST",
                        "",
                        "file:///private/data"
                )
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> EarlyDisplay.registerPromotion(
                        "test:credentials",
                        "TEST",
                        "",
                        "https://user:password@example.com/"
                )
        );
        assertFalse(PromotionRegistry.snapshot().stream().anyMatch(entry -> entry.id().startsWith("test:")));
    }
}
