package dev.fabricearlydisplay.api;

import java.util.Optional;
import java.util.OptionalDouble;

public interface LoadingPhase extends AutoCloseable {
    String id();

    void update(String message);

    void update(String message, double progress);

    OptionalDouble progress();

    Optional<byte[]> iconPng();

    String message();

    @Override
    void close();
}
