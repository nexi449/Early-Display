package dev.fabricearlydisplay.api;

import java.util.Optional;
import java.util.OptionalDouble;

public interface LoadingPhase extends AutoCloseable {
    String id();

    void update(String message);

    void update(String message, double progress);

    default void update(String message, long completed, long total) {
        if (total <= 0L || completed < 0L || completed > total) {
            throw new IllegalArgumentException("Completed work must be between 0 and a positive total");
        }
        update(message, (double) completed / total);
    }

    OptionalDouble progress();

    Optional<byte[]> iconPng();

    String message();

    @Override
    void close();
}
