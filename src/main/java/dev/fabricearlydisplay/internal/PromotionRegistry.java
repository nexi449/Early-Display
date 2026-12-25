package dev.fabricearlydisplay.internal;

import dev.fabricearlydisplay.api.PromotionHandle;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public final class PromotionRegistry {
    private static final AtomicLong NEXT_SEQUENCE = new AtomicLong();
    private static final ConcurrentHashMap<String, Entry> ENTRIES = new ConcurrentHashMap<>();
    private static volatile List<PromotionSnapshot> SNAPSHOT = List.of();

    static {
        addBuiltIn(
                "early-display:armorvisibility",
                "ARMORVISIBILITY",
                "HIDE ARMOR VISUALLY, KEEP PROTECTION",
                "https://modrinth.com/mod/armorvisibility"
        );
        addBuiltIn(
                "early-display:fov-changer",
                "FOV-CHANGER",
                "SET YOUR FOV FROM 1 TO 200",
                "https://modrinth.com/mod/fov-changer"
        );
        addBuiltIn(
                "early-display:tools-and-trims",
                "TOOLS & TRIMS",
                "ADD SMITHING RECIPES FOR ALL TOOLS",
                "https://modrinth.com/mod/tools-trims"
        );
        rebuildSnapshot();
    }

    private PromotionRegistry() {
    }

    public static PromotionHandle register(
            String id,
            String title,
            String description,
            String url,
            byte[] iconPng
    ) {
        String normalizedId = normalizeId(id);
        String normalizedTitle = normalizeText(title, "title", 28, true);
        String normalizedDescription = normalizeText(description, "description", 72, false);
        String normalizedUrl = normalizeUrl(url);
        PngIconValidator.validate(iconPng, "Promotion icon");

        Entry entry = new Entry(
                NEXT_SEQUENCE.incrementAndGet(),
                normalizedId,
                normalizedTitle,
                normalizedDescription,
                normalizedUrl,
                iconPng == null ? null : iconPng.clone()
        );
        if (ENTRIES.putIfAbsent(normalizedId, entry) != null) {
            throw new IllegalArgumentException("A promotion is already registered with id " + normalizedId);
        }
        rebuildSnapshot();
        return new Registration(entry);
    }

    public static List<PromotionSnapshot> snapshot() {
        return SNAPSHOT;
    }

    private static void addBuiltIn(String id, String title, String description, String url) {
        Entry entry = new Entry(
                NEXT_SEQUENCE.incrementAndGet(),
                id,
                title,
                description,
                url,
                null
        );
        ENTRIES.put(id, entry);
    }

    private static synchronized void rebuildSnapshot() {
        List<Entry> entries = new ArrayList<>(ENTRIES.values());
        entries.sort(Comparator.comparingLong(Entry::sequence));
        List<PromotionSnapshot> snapshot = new ArrayList<>(entries.size());
        for (Entry entry : entries) {
            snapshot.add(new PromotionSnapshot(
                    entry.sequence,
                    entry.id,
                    entry.title,
                    entry.description,
                    entry.url,
                    entry.iconPng
            ));
        }
        SNAPSHOT = List.copyOf(snapshot);
    }

    private static String normalizeId(String id) {
        if (id == null || !id.matches("[a-z0-9][a-z0-9_.-]*:[a-z0-9][a-z0-9_./-]*")) {
            throw new IllegalArgumentException("Promotion id must use a namespaced id such as example:project");
        }
        if (id.length() > 128) {
            throw new IllegalArgumentException("Promotion id must be at most 128 characters");
        }
        return id;
    }

    private static String normalizeText(String value, String name, int maxLength, boolean required) {
        String normalized = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        if (required && normalized.isEmpty()) {
            throw new IllegalArgumentException("Promotion " + name + " must not be blank");
        }
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException("Promotion " + name + " must be at most " + maxLength + " characters");
        }
        return normalized;
    }

    private static String normalizeUrl(String value) {
        if (value == null || value.isBlank() || value.length() > 2048) {
            throw new IllegalArgumentException("Promotion URL must be a valid HTTP or HTTPS URL");
        }
        try {
            URI uri = URI.create(value.trim());
            String scheme = uri.getScheme();
            if (uri.getHost() == null
                    || uri.getUserInfo() != null
                    || scheme == null
                    || !(scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("http"))) {
                throw new IllegalArgumentException("Promotion URL must use HTTP or HTTPS and include a host");
            }
            return uri.toASCIIString();
        } catch (IllegalArgumentException failure) {
            throw new IllegalArgumentException("Promotion URL must be a valid HTTP or HTTPS URL", failure);
        }
    }

    private record Entry(
            long sequence,
            String id,
            String title,
            String description,
            String url,
            byte[] iconPng
    ) {
    }

    public static final class PromotionSnapshot {
        private final long sequence;
        private final String id;
        private final String title;
        private final String description;
        private final String url;
        private final byte[] iconPng;

        private PromotionSnapshot(
                long sequence,
                String id,
                String title,
                String description,
                String url,
                byte[] iconPng
        ) {
            this.sequence = sequence;
            this.id = id;
            this.title = title;
            this.description = description;
            this.url = url;
            this.iconPng = iconPng == null ? null : iconPng.clone();
        }

        public long sequence() {
            return sequence;
        }

        public String id() {
            return id;
        }

        public String title() {
            return title;
        }

        public String description() {
            return description;
        }

        public String url() {
            return url;
        }

        public byte[] iconPng() {
            return iconPng == null ? null : iconPng.clone();
        }
    }

    private static final class Registration implements PromotionHandle {
        private final Entry entry;
        private final AtomicBoolean closed = new AtomicBoolean();

        private Registration(Entry entry) {
            this.entry = entry;
        }

        @Override
        public String id() {
            return entry.id;
        }

        @Override
        public void close() {
            if (closed.compareAndSet(false, true) && ENTRIES.remove(entry.id, entry)) {
                rebuildSnapshot();
            }
        }
    }
}
