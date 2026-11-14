package dev.fabricearlydisplay.internal;

import dev.fabricearlydisplay.api.LoadingPhase;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class LoadingPhaseRegistry {
    private static final AtomicLong NEXT_ID = new AtomicLong();
    private static final ConcurrentHashMap<Long, Phase> ACTIVE = new ConcurrentHashMap<>();
    private static volatile Phase loaderPhase;

    private LoadingPhaseRegistry() {
    }

    public static LoadingPhase register(String id, String initialMessage, byte[] iconPng) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Loading phase id must not be blank");
        }
        validateIcon(iconPng);
        long sequence = NEXT_ID.incrementAndGet();
        Phase phase = new Phase(sequence, id, initialMessage, iconPng);
        ACTIVE.put(sequence, phase);
        return phase;
    }

    public static synchronized void reportLoaderPhase(String message) {
        reportLoaderPhase(message, null);
    }

    public static synchronized void reportLoaderPhase(String message, Double progress) {
        if (progress != null && (!Double.isFinite(progress) || progress < 0.0 || progress > 1.0)) {
            throw new IllegalArgumentException("Progress must be a finite value between 0 and 1");
        }
        if (loaderPhase == null || loaderPhase.closed) {
            long sequence = NEXT_ID.incrementAndGet();
            loaderPhase = new Phase(sequence, "fabric:loading-mods", message, null);
            if (progress != null) {
                loaderPhase.update(message, progress);
            }
            ACTIVE.put(sequence, loaderPhase);
        } else {
            if (progress == null) {
                loaderPhase.update(message);
            } else {
                loaderPhase.update(message, progress);
            }
        }
    }

    public static synchronized void finishLoaderPhase() {
        if (loaderPhase != null) {
            loaderPhase.close();
            loaderPhase = null;
        }
    }

    private static void validateIcon(byte[] iconPng) {
        if (iconPng == null) {
            return;
        }
        if (iconPng.length < 24 || iconPng.length > 32 * 1024
                || iconPng[0] != (byte) 0x89
                || iconPng[1] != 0x50
                || iconPng[2] != 0x4E
                || iconPng[3] != 0x47
                || iconPng[4] != 0x0D
                || iconPng[5] != 0x0A
                || iconPng[6] != 0x1A
                || iconPng[7] != 0x0A
                || iconPng[12] != 0x49
                || iconPng[13] != 0x48
                || iconPng[14] != 0x44
                || iconPng[15] != 0x52) {
            throw new IllegalArgumentException("Loading phase icon must be a PNG no larger than 32 KiB");
        }
        int width = readInt(iconPng, 16);
        int height = readInt(iconPng, 20);
        if (width < 1 || width > 128 || height < 1 || height > 128) {
            throw new IllegalArgumentException("Loading phase icon dimensions must be at most 128 by 128");
        }
    }

    private static int readInt(byte[] bytes, int offset) {
        return (bytes[offset] & 0xFF) << 24
                | (bytes[offset + 1] & 0xFF) << 16
                | (bytes[offset + 2] & 0xFF) << 8
                | bytes[offset + 3] & 0xFF;
    }

    public static Optional<PhaseSnapshot> current() {
        Phase current = null;
        for (Phase phase : ACTIVE.values()) {
            if (current == null || phase.sequence > current.sequence) {
                current = phase;
            }
        }
        return current == null ? Optional.empty() : Optional.of(current.snapshot());
    }

    public static final class PhaseSnapshot {
        private final long sequence;
        private final String id;
        private final String message;
        private final Double progress;
        private final byte[] iconPng;

        private PhaseSnapshot(long sequence, String id, String message, Double progress, byte[] iconPng) {
            this.sequence = sequence;
            this.id = id;
            this.message = message;
            this.progress = progress;
            this.iconPng = iconPng;
        }

        public long sequence() {
            return sequence;
        }

        public String id() {
            return id;
        }

        public String message() {
            return message;
        }

        public Double progress() {
            return progress;
        }

        public byte[] iconPng() {
            return iconPng == null ? null : iconPng.clone();
        }
    }

    private static final class Phase implements LoadingPhase {
        private final long sequence;
        private final String id;
        private final byte[] iconPng;
        private volatile String message;
        private volatile Double progress;
        private volatile boolean closed;

        private Phase(long sequence, String id, String message, byte[] iconPng) {
            this.sequence = sequence;
            this.id = id;
            this.message = message == null ? "" : message;
            this.iconPng = iconPng == null ? null : iconPng.clone();
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public void update(String message) {
            ensureOpen();
            this.message = message == null ? "" : message;
            this.progress = null;
        }

        @Override
        public void update(String message, double progress) {
            ensureOpen();
            if (!Double.isFinite(progress) || progress < 0.0 || progress > 1.0) {
                throw new IllegalArgumentException("Progress must be a finite value between 0 and 1");
            }
            this.message = message == null ? "" : message;
            this.progress = progress;
        }

        @Override
        public OptionalDouble progress() {
            Double current = progress;
            return current == null ? OptionalDouble.empty() : OptionalDouble.of(current);
        }

        @Override
        public Optional<byte[]> iconPng() {
            return iconPng == null ? Optional.empty() : Optional.of(iconPng.clone());
        }

        @Override
        public String message() {
            return message;
        }

        @Override
        public void close() {
            closed = true;
            ACTIVE.remove(sequence, this);
        }

        private void ensureOpen() {
            if (closed) {
                throw new IllegalStateException("Loading phase is closed");
            }
        }

        private PhaseSnapshot snapshot() {
            return new PhaseSnapshot(sequence, id, message, progress, iconPng);
        }
    }
}
