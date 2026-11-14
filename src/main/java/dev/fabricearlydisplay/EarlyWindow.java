package dev.fabricearlydisplay;

import dev.fabricearlydisplay.internal.LoadingPhaseRegistry;
import dev.fabricearlydisplay.internal.LoadingPhaseRegistry.PhaseSnapshot;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryStack;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;

public final class EarlyWindow {
    private static final int WIDTH = 854;
    private static final int HEIGHT = 480;
    private static final AtomicBoolean RUNNING = new AtomicBoolean();
    private static volatile long window;

    private EarlyWindow() {
    }

    static void start(DisplayConfig config, DisplayInfo info) {
        if (!RUNNING.compareAndSet(false, true)) {
            return;
        }

        try {
            GLFWErrorCallback previousCallback = GLFW.glfwSetErrorCallback(
                    GLFWErrorCallback.createPrint(System.err)
            );
            try {
                if (!GLFW.glfwInit()) {
                    throw new IllegalStateException("GLFW initialization failed");
                }
            } finally {
                GLFWErrorCallback installed = GLFW.glfwSetErrorCallback(previousCallback);
                if (installed != null) {
                    installed.free();
                }
            }
        } catch (RuntimeException | Error failure) {
            RUNNING.set(false);
            throw failure;
        }

        CountDownLatch firstFrame = new CountDownLatch(1);
        Thread thread = new Thread(() -> render(config, info, firstFrame), "Early Display");
        thread.setDaemon(true);
        try {
            thread.start();
        } catch (RuntimeException | Error failure) {
            RUNNING.set(false);
            throw failure;
        }
        try {
            if (!firstFrame.await(1, TimeUnit.SECONDS)) {
                EarlyDisplayEntrypoint.LOGGER.warn(
                        "Early display did not become ready in time; continuing startup without it"
                );
                stop();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            stop();
            throw new IllegalStateException("Interrupted while starting the early display", interrupted);
        }
    }

    public static void stop() {
        if (!RUNNING.getAndSet(false)) {
            return;
        }
        long currentWindow = window;
        if (currentWindow != 0L) {
            GLFW.glfwPostEmptyEvent();
        }
    }

    private static void render(DisplayConfig config, DisplayInfo info, CountDownLatch firstFrame) {
        long handle = 0L;
        int mascotTexture = 0;
        int phaseIconTexture = 0;
        long activePhaseSequence = Long.MIN_VALUE;
        boolean contextReady = false;
        try {
            if (!RUNNING.get()) {
                return;
            }
            GLFW.glfwDefaultWindowHints();
            GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 2);
            GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 1);
            GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
            GLFW.glfwWindowHint(GLFW.GLFW_RESIZABLE, GLFW.GLFW_TRUE);
            handle = GLFW.glfwCreateWindow(
                    WIDTH,
                    HEIGHT,
                    "Minecraft " + info.minecraftVersion(),
                    0L,
                    0L
            );
            if (handle == 0L) {
                throw new IllegalStateException("GLFW could not create the early display window");
            }
            window = handle;
            centerWindow(handle);
            GLFW.glfwMakeContextCurrent(handle);
            contextReady = true;
            GL.createCapabilities();
            GLFW.glfwSwapInterval(1);
            try {
                mascotTexture = loadMascot();
            } catch (IOException failure) {
                EarlyDisplayEntrypoint.LOGGER.warn("Could not load Fabric mascot animation", failure);
            }
            long nextInformationUpdate = 0L;
            long lastMemoryUpdate = 0L;
            String task = "";
            String phase = "";
            String heading = makeHeading(
                    phase.isBlank() && task.isBlank() ? "FABRIC LOADER" : phase,
                    task,
                    0
            );
            String loadingDetail = "";
            Double phaseProgress = null;
            String minecraftFooter = "MINECRAFT " + info.minecraftVersion();
            String loaderFooter = "FABRIC LOADER " + info.loaderVersion();
            String memoryLine = "";
            double memoryProgress = 0.0;

            boolean shown = false;
            while (RUNNING.get() && !GLFW.glfwWindowShouldClose(handle)) {
                long now = System.nanoTime();
                if (now >= nextInformationUpdate) {
                    PhaseSnapshot current = LoadingPhaseRegistry.current().orElse(null);
                    if (current != null) {
                        String currentPhase = current.id();
                        String currentTask = current.message();
                        boolean textChanged = !phase.equals(currentPhase) || !task.equals(currentTask);
                        phase = currentPhase;
                        task = currentTask;
                        phaseProgress = current.progress();
                        loadingDetail = phaseProgress == null
                                ? ""
                                : phase.startsWith("fabric:loading-mods") ? "LOADING MODS" : "LOADING PHASE";
                        if (current.sequence() != activePhaseSequence) {
                            if (phaseIconTexture != 0) {
                                GL11.glDeleteTextures(phaseIconTexture);
                                phaseIconTexture = 0;
                            }
                            byte[] icon = config.loadingInformation() ? current.iconPng() : null;
                            if (icon != null) {
                                try {
                                    phaseIconTexture = loadPhaseIcon(icon);
                                } catch (IOException | RuntimeException failure) {
                                    EarlyDisplayEntrypoint.LOGGER.warn(
                                            "Could not load loading-phase icon for {}",
                                            current.id(),
                                            failure
                                    );
                                }
                            }
                            activePhaseSequence = current.sequence();
                            textChanged = true;
                        }
                        if (textChanged) {
                            heading = makeHeading(phase, task, phaseIconTexture);
                        }
                    } else {
                        boolean textChanged = !phase.isEmpty() || !task.isEmpty();
                        phase = "";
                        task = "";
                        phaseProgress = null;
                        loadingDetail = "";
                        if (activePhaseSequence != Long.MIN_VALUE) {
                            if (phaseIconTexture != 0) {
                                GL11.glDeleteTextures(phaseIconTexture);
                                phaseIconTexture = 0;
                            }
                            activePhaseSequence = Long.MIN_VALUE;
                            textChanged = true;
                        }
                        if (textChanged) {
                            heading = makeHeading(phase, task, phaseIconTexture);
                        }
                    }
                    nextInformationUpdate = now + 250_000_000L;
                }
                if (now >= lastMemoryUpdate) {
                    Runtime runtime = Runtime.getRuntime();
                    long used = runtime.totalMemory() - runtime.freeMemory();
                    long allocated = runtime.totalMemory();
                    long maximum = runtime.maxMemory();
                    long denominator = Math.max(1L, maximum);
                    memoryProgress = clamp((double) used / denominator);
                    memoryLine = String.format(
                            "MEMORY: %d/%d/%dMB (%d%%)",
                            toMegabytes(used),
                            toMegabytes(allocated),
                            toMegabytes(maximum),
                            Math.round(memoryProgress * 100.0)
                    );
                    lastMemoryUpdate = now + 500_000_000L;
                }

                int framebufferWidth;
                int framebufferHeight;
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    IntBuffer width = stack.mallocInt(1);
                    IntBuffer height = stack.mallocInt(1);
                    GLFW.glfwGetFramebufferSize(handle, width, height);
                    framebufferWidth = width.get(0);
                    framebufferHeight = height.get(0);
                }
                renderFrame(
                        framebufferWidth,
                        framebufferHeight,
                        config,
                        heading,
                        loadingDetail,
                        minecraftFooter,
                        loaderFooter,
                        memoryLine,
                        memoryProgress,
                        phaseProgress,
                        mascotTexture,
                        phaseIconTexture,
                        now
                );
                GLFW.glfwSwapBuffers(handle);
                long frameDeadline = now + 16_666_667L;
                if (!shown && RUNNING.get()) {
                    GLFW.glfwShowWindow(handle);
                    shown = true;
                    firstFrame.countDown();
                }
                GLFW.glfwPollEvents();
                long frameTimeLeft = frameDeadline - System.nanoTime();
                if (frameTimeLeft > 0L) {
                    LockSupport.parkNanos(frameTimeLeft);
                }
            }
        } catch (RuntimeException | LinkageError failure) {
            EarlyDisplayEntrypoint.LOGGER.error("Early display renderer stopped unexpectedly", failure);
        } finally {
            RUNNING.set(false);
            try {
                if (contextReady) {
                    try {
                        if (phaseIconTexture != 0) {
                            GL11.glDeleteTextures(phaseIconTexture);
                        }
                        if (mascotTexture != 0) {
                            GL11.glDeleteTextures(mascotTexture);
                        }
                    } catch (RuntimeException | LinkageError failure) {
                        EarlyDisplayEntrypoint.LOGGER.warn("Could not release early display textures", failure);
                    }
                    GLFW.glfwMakeContextCurrent(0L);
                }
            } catch (RuntimeException | LinkageError failure) {
                EarlyDisplayEntrypoint.LOGGER.warn("Could not release the early OpenGL context", failure);
            } finally {
                if (handle != 0L) {
                    try {
                        GLFW.glfwDestroyWindow(handle);
                    } catch (RuntimeException | LinkageError failure) {
                        EarlyDisplayEntrypoint.LOGGER.warn("Could not destroy the early display window", failure);
                    }
                }
                window = 0L;
                firstFrame.countDown();
            }
        }
    }

    private static void centerWindow(long handle) {
        long monitor = GLFW.glfwGetPrimaryMonitor();
        if (monitor == 0L) {
            GLFW.glfwSetWindowPos(handle, 100, 100);
            return;
        }
        org.lwjgl.glfw.GLFWVidMode mode = GLFW.glfwGetVideoMode(monitor);
        if (mode != null) {
            GLFW.glfwSetWindowPos(handle, (mode.width() - WIDTH) / 2, (mode.height() - HEIGHT) / 2);
        }
    }

    private static void renderFrame(
            int width,
            int height,
            DisplayConfig config,
            String heading,
            String loadingDetail,
            String minecraftFooter,
            String loaderFooter,
            String memoryLine,
            double memoryProgress,
            Double phaseProgress,
            int mascotTexture,
            int phaseIconTexture,
            long now
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }

        float scale = Math.min(width / (float) WIDTH, height / (float) HEIGHT);
        float offsetX = (width - WIDTH * scale) * 0.5f;
        float offsetY = (height - HEIGHT * scale) * 0.5f;
        GL11.glViewport(0, 0, width, height);
        GL11.glClearColor(
                ((config.backgroundColor() >> 16) & 0xFF) / 255.0f,
                ((config.backgroundColor() >> 8) & 0xFF) / 255.0f,
                (config.backgroundColor() & 0xFF) / 255.0f,
                1.0f
        );
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0.0, width, height, 0.0, -1.0, 1.0);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        GL11.glPushMatrix();
        GL11.glTranslatef(offsetX, offsetY, 0.0f);
        GL11.glScalef(scale, scale, 1.0f);

        if (config.memoryInformation()) {
            drawBar(223, 10, 408, 20, config.backgroundColor(), 0x00C800, memoryProgress, 1.0);
            drawCentered(memoryLine, 427, 38, 2, 0xFFFFFF);
        }

        if (config.loadingInformation()) {
            if (phaseIconTexture != 0) {
                drawPhaseIcon(phaseIconTexture, 188, 252, 28);
            }
            int headingScale = heading.length() > 34 ? 1 : 2;
            drawCentered(heading, phaseIconTexture == 0 ? 431 : 446, 257, headingScale, 0xFFFFFF);
            drawBar(
                    227,
                    279,
                    408,
                    20,
                    config.backgroundColor(),
                    0xFFFFFF,
                    null,
                    config.reducedAnimation() ? 0.0 : config.animationSpeed()
            );
            if (phaseProgress != null) {
                drawCentered(loadingDetail, 427, 314, 1, 0xFFFFFF);
                drawBar(227, 333, 408, 12, config.backgroundColor(), 0xFFFFFF, phaseProgress, 0.0);
            }
        }

        if (mascotTexture != 0) {
            double elapsed = now / 1_000_000_000.0 * config.animationSpeed();
            boolean animate = config.mascotAnimation() && !config.reducedAnimation();
            double phaseValue = animate ? elapsed * Math.PI * 2.0 : 0.0;
            double bounce = animate ? Math.sin(phaseValue) * 2.0 : 0.0;
            double rotation = animate ? Math.sin(phaseValue * 0.5) * 3.0 : 0.0;
            int sprite = animate ? (int) (elapsed * 8.0) % 8 : 0;
            drawMascot(mascotTexture, sprite, WIDTH - 117, (float) (HEIGHT - 113 + bounce), rotation);
        }

        drawText(minecraftFooter, 12, 452, 2, 0xFFFFFF);
        drawText(loaderFooter, WIDTH - 12 - textWidth(loaderFooter, 2), 452, 2, 0xFFFFFF);

        GL11.glPopMatrix();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    private static void drawBar(
            int x,
            int y,
            int width,
            int height,
            int backgroundColor,
            int fillColor,
            Double determinate,
            double animationSpeed
    ) {
        rect(x, y, width, height, 0xFFFFFF);
        rect(x + 2, y + 2, width - 4, height - 4, backgroundColor);
        if (determinate != null) {
            rect(x + 3, y + 3, Math.max(0, (int) ((width - 6) * clamp(determinate))), height - 6, 0xFFFFFF);
        } else {
            int innerWidth = width - 6;
            int blockWidth = Math.max(8, innerWidth / 24);
            int position = animationSpeed == 0.0
                    ? (innerWidth - blockWidth) / 2
                    : (int) ((System.nanoTime() / (8_000_000L / animationSpeed)) % (innerWidth + blockWidth))
                    - blockWidth;
            int left = Math.max(0, position);
            int right = Math.min(innerWidth, position + blockWidth);
            if (right > left) {
                rect(x + 3 + left, y + 3, right - left, height - 6, fillColor);
            }
        }
    }

    private static void drawMascot(int texture, int sprite, float x, float y, double rotation) {
        float size = 96.0f;
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glPushMatrix();
        GL11.glTranslatef(x + size * 0.5f, y + size * 0.5f, 0.0f);
        GL11.glRotated(rotation, 0.0, 0.0, 1.0);
        GL11.glBegin(GL11.GL_QUADS);
        float u0 = sprite / 8.0f;
        float u1 = (sprite + 1) / 8.0f;
        GL11.glTexCoord2f(u0, 1.0f);
        GL11.glVertex2f(-size * 0.5f, -size * 0.5f);
        GL11.glTexCoord2f(u1, 1.0f);
        GL11.glVertex2f(size * 0.5f, -size * 0.5f);
        GL11.glTexCoord2f(u1, 0.0f);
        GL11.glVertex2f(size * 0.5f, size * 0.5f);
        GL11.glTexCoord2f(u0, 0.0f);
        GL11.glVertex2f(-size * 0.5f, size * 0.5f);
        GL11.glEnd();
        GL11.glPopMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
    }

    private static int loadMascot() throws IOException {
        try (InputStream input = EarlyWindow.class.getResourceAsStream(
                "/assets/fabric_early_display/mascot_sheet.png")) {
            if (input == null) {
                EarlyDisplayEntrypoint.LOGGER.warn("Fabric mascot sprite sheet is missing");
                return 0;
            }
            BufferedImage image = ImageIO.read(input);
            if (image == null || image.getWidth() % 8 != 0) {
                throw new IOException("Invalid Fabric mascot sprite sheet");
            }
            return uploadTexture(image);
        }
    }

    private static int loadPhaseIcon(byte[] png) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        if (image == null || image.getWidth() > 128 || image.getHeight() > 128) {
            throw new IOException("Invalid loading-phase icon");
        }
        return uploadTexture(image);
    }

    private static int uploadTexture(BufferedImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        int[] pixels = image.getRGB(0, 0, width, height, null, 0, width);
        ByteBuffer rgba = BufferUtils.createByteBuffer(width * height * 4);
        for (int y = height - 1; y >= 0; y--) {
            for (int x = 0; x < width; x++) {
                int pixel = pixels[y * width + x];
                rgba.put((byte) (pixel >> 16));
                rgba.put((byte) (pixel >> 8));
                rgba.put((byte) pixel);
                rgba.put((byte) (pixel >>> 24));
            }
        }
        rgba.flip();
        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
        GL11.glTexImage2D(
                GL11.GL_TEXTURE_2D,
                0,
                GL11.GL_RGBA,
                width,
                height,
                0,
                GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE,
                rgba
        );
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        return texture;
    }

    private static void drawPhaseIcon(int texture, float x, float y, float size) {
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0.0f, 1.0f);
        GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(1.0f, 1.0f);
        GL11.glVertex2f(x + size, y);
        GL11.glTexCoord2f(1.0f, 0.0f);
        GL11.glVertex2f(x + size, y + size);
        GL11.glTexCoord2f(0.0f, 0.0f);
        GL11.glVertex2f(x, y + size);
        GL11.glEnd();
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
    }

    private static void drawCentered(String text, int centerX, int y, int scale, int color) {
        drawText(text, centerX - textWidth(text, scale) / 2, y, scale, color);
    }

    private static void drawText(String text, int x, int y, int scale, int color) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        setColor(color);
        GL11.glBegin(GL11.GL_QUADS);
        int cursor = x;
        for (int index = 0; index < text.length(); index++) {
            String[] glyph = PixelFont.glyph(text.charAt(index));
            for (int row = 0; row < glyph.length; row++) {
                for (int column = 0; column < 5; column++) {
                    if (glyph[row].charAt(column) == '1') {
                        quad(cursor + column * scale, y + row * scale, scale, scale);
                    }
                }
            }
            cursor += 6 * scale;
        }
        GL11.glEnd();
    }

    private static int textWidth(String text, int scale) {
        return text.isEmpty() ? 0 : text.length() * 6 * scale - scale;
    }

    private static String makeHeading(String phase, String task, int phaseIconTexture) {
        String text;
        if (phase.equals("fabric:loading-mods")) {
            text = task;
        } else if (phase.isBlank()) {
            text = task.isBlank() ? "STARTING MINECRAFT" : task;
        } else {
            text = task.isBlank() ? phase : phase + ": " + task;
        }
        return truncate(text, 66);
    }

    private static String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength - 3) + "...";
    }

    private static void rect(float x, float y, float width, float height, int color) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        setColor(color);
        GL11.glBegin(GL11.GL_QUADS);
        quad(x, y, width, height);
        GL11.glEnd();
    }

    private static void quad(float x, float y, float width, float height) {
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x + width, y);
        GL11.glVertex2f(x + width, y + height);
        GL11.glVertex2f(x, y + height);
    }

    private static void setColor(int color) {
        GL11.glColor4f(
                ((color >> 16) & 0xFF) / 255.0f,
                ((color >> 8) & 0xFF) / 255.0f,
                (color & 0xFF) / 255.0f,
                1.0f
        );
    }

    private static long toMegabytes(long bytes) {
        return bytes / (1024L * 1024L);
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
