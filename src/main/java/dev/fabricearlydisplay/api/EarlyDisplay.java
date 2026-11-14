package dev.fabricearlydisplay.api;

import dev.fabricearlydisplay.internal.LoadingPhaseRegistry;

public final class EarlyDisplay {
    private EarlyDisplay() {
    }

    public static LoadingPhase registerPhase(String id, String initialMessage) {
        return LoadingPhaseRegistry.register(id, initialMessage, null);
    }

    public static LoadingPhase registerPhase(String id, String initialMessage, byte[] iconPng) {
        return LoadingPhaseRegistry.register(id, initialMessage, iconPng);
    }
}
