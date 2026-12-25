package dev.fabricearlydisplay.internal;

public final class PngIconValidator {
    private PngIconValidator() {
    }

    public static void validate(byte[] png, String description) {
        if (png == null) {
            return;
        }
        if (png.length < 24 || png.length > 32 * 1024
                || png[0] != (byte) 0x89
                || png[1] != 0x50
                || png[2] != 0x4E
                || png[3] != 0x47
                || png[4] != 0x0D
                || png[5] != 0x0A
                || png[6] != 0x1A
                || png[7] != 0x0A
                || png[12] != 0x49
                || png[13] != 0x48
                || png[14] != 0x44
                || png[15] != 0x52) {
            throw new IllegalArgumentException(description + " must be a PNG no larger than 32 KiB");
        }
        int width = readInt(png, 16);
        int height = readInt(png, 20);
        if (width < 1 || width > 128 || height < 1 || height > 128) {
            throw new IllegalArgumentException(description + " dimensions must be at most 128 by 128");
        }
    }

    private static int readInt(byte[] bytes, int offset) {
        return (bytes[offset] & 0xFF) << 24
                | (bytes[offset + 1] & 0xFF) << 16
                | (bytes[offset + 2] & 0xFF) << 8
                | bytes[offset + 3] & 0xFF;
    }
}
