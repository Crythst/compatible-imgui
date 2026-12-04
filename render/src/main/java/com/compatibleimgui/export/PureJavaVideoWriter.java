package com.compatibleimgui.export;

import com.compatibleimgui.Reflect;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Drop-in replacement for Flashback's FFmpeg writer. It encodes H.264/MP4 with
 * JCodec and writes PNG sequences with a tiny built-in PNG writer. No native
 * libraries are touched.
 *
 * <p>Flashback is an optional runtime dependency, so this class intentionally
 * speaks to its records/enums through reflection. The mixin wraps the instance
 * in a dynamic proxy implementing Flashback's {@code VideoWriter} interface.</p>
 */
public final class PureJavaVideoWriter {

    private final Object settings;
    private final String filename;
    private final boolean png;
    private final ArrayBlockingQueue<Frame> queue = new ArrayBlockingQueue<>(16);
    private final AtomicBoolean finishing = new AtomicBoolean(false);
    private final AtomicBoolean finished = new AtomicBoolean(false);
    private final AtomicReference<Throwable> error = new AtomicReference<>();
    private final Thread thread;

    private int sequence;

    private record Frame(byte[] rgba, int width, int height) {
    }

    public PureJavaVideoWriter(Object settings, String filename) {
        this.settings = settings;
        this.filename = filename;

        Object container = Reflect.call(settings, "container");
        String containerName = container instanceof Enum<?> e ? e.name() : String.valueOf(container);
        boolean imageSequence = Boolean.TRUE.equals(Reflect.call(container, "isImageSequence"));
        this.png = imageSequence
            || containerName.equals("PNG_SEQUENCE")
            || containerName.equals("GIF")
            || containerName.equals("WEBP");

        this.thread = new Thread(this::run, "compatible-imgui-encoder");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    public void encode(Object src) {
        checkError();
        if (finishing.get() || finished.get()) {
            throw new IllegalStateException("Cannot encode after finish");
        }
        int width = number(src, "width").intValue();
        int height = number(src, "height").intValue();
        long size = number(src, "size").longValue();
        long pixels = number(src, "pixels").longValue();
        Object format = Reflect.get(src, "format");
        String formatName = format instanceof Enum<?> e ? e.name() : String.valueOf(format);

        byte[] rgba = readRgba(pixels, size, width, height, formatName);
        try {
            while (!this.queue.offer(new Frame(rgba, width, height), 10, TimeUnit.MILLISECONDS)) {
                checkError();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    private static Number number(Object instance, String name) {
        Object value = Reflect.get(instance, name);
        return value instanceof Number n ? n : 0;
    }

    private static byte[] readRgba(long pixels, long size, int width, int height, String format) {
        ByteBuffer input = MemoryUtil.memByteBuffer(pixels, (int) size);
        byte[] rgba = new byte[width * height * 4];

        switch (format) {
            case "RGBA_U8" -> input.get(rgba);
            case "GRAY_F32" -> {
                for (int i = 0; i < width * height; i++) {
                    float value = input.getFloat();
                    int gray = (int) (Math.max(0f, Math.min(1f, value)) * 255f);
                    rgba[i * 4] = (byte) gray;
                    rgba[i * 4 + 1] = (byte) gray;
                    rgba[i * 4 + 2] = (byte) gray;
                    rgba[i * 4 + 3] = (byte) 255;
                }
            }
            default -> throw new UnsupportedOperationException(
                "CUSTOM pixel format is not supported by the pure-Java exporter");
        }
        return rgba;
    }

    private void run() {
        try {
            Path output = (Path) Reflect.call(this.settings, "output");
            if (this.png) {
                runPng(output);
            } else {
                runMp4(output);
            }
            this.finished.set(true);
        } catch (Throwable t) {
            this.error.set(t);
            this.finished.set(true);
        }
    }

    private void runMp4(Path output) throws IOException {
        if (output.getParent() != null) {
            Files.createDirectories(output.getParent());
        }
        int width = ((Number) Reflect.call(this.settings, "resolutionX")).intValue();
        int height = ((Number) Reflect.call(this.settings, "resolutionY")).intValue();
        double framerate = ((Number) Reflect.call(this.settings, "framerate")).doubleValue();
        try (Mp4VideoSink sink = new Mp4VideoSink(output, width, height, framerate)) {
            while (true) {
                Frame frame = this.queue.poll(10, TimeUnit.MILLISECONDS);
                if (frame == null) {
                    if (this.finishing.get()) {
                        break;
                    }
                    continue;
                }
                sink.addRgba(frame.rgba);
                checkError();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }

    private void runPng(Path output) throws IOException {
        boolean outputIsDirectory = Files.isDirectory(output);
        int startTick = number(this.settings, "startTick").intValue();
        int endTick = number(this.settings, "endTick").intValue();
        String pngSequenceFormat = (String) Reflect.call(this.settings, "pngSequenceFormat");
        boolean multiple = outputIsDirectory || startTick != endTick || pngSequenceFormat != null;

        if (output.getParent() != null && !outputIsDirectory) {
            Files.createDirectories(output.getParent());
        }
        if (outputIsDirectory) {
            Files.createDirectories(output);
        }

        while (true) {
            Frame frame;
            try {
                frame = this.queue.poll(10, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException(e);
            }
            if (frame == null) {
                if (this.finishing.get()) {
                    break;
                }
                continue;
            }

            this.sequence++;
            Path target;
            if (multiple) {
                String format = pngSequenceFormat;
                if (format == null) {
                    format = "%04d";
                }
                String name;
                try {
                    name = String.format(Locale.ROOT, format, this.sequence);
                } catch (Exception e) {
                    name = String.format(Locale.ROOT, "%04d", this.sequence);
                }
                if (!name.toLowerCase(Locale.ROOT).endsWith(".png")) {
                    name += ".png";
                }
                if (outputIsDirectory) {
                    target = output.resolve(name);
                } else {
                    String prefix = output.getFileName().toString() + "-";
                    target = output.resolveSibling(prefix + name);
                }
            } else {
                target = output;
                if (!target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")) {
                    target = target.resolveSibling(target.getFileName() + ".png");
                }
            }

            PngWriter.write(target, frame.rgba, frame.width, frame.height);
            checkError();
        }
    }

    public void finish(Consumer<String> wait) {
        this.finishing.set(true);
        while (!this.finished.get()) {
            checkError();
            wait.accept("compatible-imgui encoder");
            java.util.concurrent.locks.LockSupport.parkNanos(100_000L);
        }
        checkError();
    }

    private void checkError() {
        Throwable t = this.error.get();
        if (t != null) {
            if (t instanceof RuntimeException re) {
                throw re;
            }
            if (t instanceof Error e) {
                throw e;
            }
            throw new RuntimeException(t);
        }
    }

    public void close() {
        this.finishing.set(true);
    }
}
