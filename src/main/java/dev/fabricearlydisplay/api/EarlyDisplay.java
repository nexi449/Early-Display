package dev.fabricearlydisplay.api;

import dev.fabricearlydisplay.internal.LoadingPhaseRegistry;
import dev.fabricearlydisplay.internal.PromotionRegistry;

public final class EarlyDisplay {
    private EarlyDisplay() {
    }

    public static LoadingPhase registerPhase(String id, String initialMessage) {
        return LoadingPhaseRegistry.register(id, initialMessage, null);
    }

    public static LoadingPhase registerPhase(String id, String initialMessage, byte[] iconPng) {
        return LoadingPhaseRegistry.register(id, initialMessage, iconPng);
    }

    public static PromotionHandle registerPromotion(
            String id,
            String title,
            String description,
            String url
    ) {
        return PromotionRegistry.register(id, title, description, url, null);
    }

    public static PromotionHandle registerPromotion(
            String id,
            String title,
            String description,
            String url,
            byte[] iconPng
    ) {
        return PromotionRegistry.register(id, title, description, url, iconPng);
    }
}
