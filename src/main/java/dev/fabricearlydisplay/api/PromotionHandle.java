package dev.fabricearlydisplay.api;

public interface PromotionHandle extends AutoCloseable {
    String id();

    @Override
    void close();
}
