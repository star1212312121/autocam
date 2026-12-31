package com.seaz.autocam;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public final class CamLog {
    private CamLog() {}

    private static final int CAPACITY = 4096;
    private static final String POISON = "\0";
    private static final DateTimeFormatter FILE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private static volatile ArrayBlockingQueue<String> queue;
    private static volatile Thread writer;
    private static final AtomicLong droppedCount = new AtomicLong();

    public static void start(Path folder) {
        if (queue != null) return;
        droppedCount.set(0);
        ArrayBlockingQueue<String> q = new ArrayBlockingQueue<>(CAPACITY);
        queue = q;

        Path file = folder.resolve(LocalDateTime.now().format(FILE_FMT) + ".jsonl");
        Thread t = new Thread(() -> writerLoop(q, file), "autocam-log");
        t.setDaemon(true);
        t.start();
        writer = t;
    }

    public static void emit(String kind, String actor, String other, float x, float y) {
        ArrayBlockingQueue<String> q = queue;
        if (q == null) return;
        String json = line(System.currentTimeMillis(), kind, actor, other, x, y);
        if (!q.offer(json)) {
            q.poll();
            q.offer(json);
            droppedCount.incrementAndGet();
        }
    }

    public static void stop() {
        ArrayBlockingQueue<String> q = queue;
        if (q == null) return;
        q.offer(POISON);
        Thread t = writer;
        if (t != null) {
            try { t.join(2000); } catch (InterruptedException ignored) {}
        }
        queue = null;
        writer = null;
    }

    public static long dropped() { return droppedCount.get(); }

    public static String line(long ms, String kind, String actor, String other, float x, float y) {
        StringBuilder sb = new StringBuilder(128);
        sb.append("{\"v\":1,\"t\":").append(ms);
        sb.append(",\"k\":\"").append(kind).append('"');
        if (actor != null) { sb.append(",\"a\":\""); jsonEscape(sb, actor); sb.append('"'); }
        if (other != null) { sb.append(",\"b\":\""); jsonEscape(sb, other); sb.append('"'); }
        if (x != 0) sb.append(",\"x\":").append(x);
        if (y != 0) sb.append(",\"y\":").append(y);
        sb.append('}');
        return sb.toString();
    }

    private static void jsonEscape(StringBuilder sb, String s) {
        for (int i = 0, len = s.length(); i < len; i++) {
            char c = s.charAt(i);
            if (c == '"') sb.append("\\\"");
            else if (c == '\\') sb.append("\\\\");
            else if (c < 0x20) sb.append("\\u").append(String.format("%04x", (int) c));
            else sb.append(c);
        }
    }

    private static void writerLoop(ArrayBlockingQueue<String> q, Path file) {
        boolean warned = false;
        try {
            Files.createDirectories(file.getParent());
            try (BufferedWriter bw = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                long lastFlush = System.currentTimeMillis();
                while (true) {
                    String line = q.poll(1, TimeUnit.SECONDS);
                    if (line != null) {
                        if (line.equals(POISON)) break;
                        try {
                            bw.write(line);
                            bw.newLine();
                        } catch (IOException e) {
                            if (!warned) { AutocamMod.LOG.warn("autocam-log: write error", e); warned = true; }
                            droppedCount.incrementAndGet();
                        }
                    }
                    long now = System.currentTimeMillis();
                    if (now - lastFlush >= 1000) {
                        try { bw.flush(); } catch (IOException ignored) {}
                        lastFlush = now;
                    }
                }
                bw.flush();
            }
        } catch (Exception e) {
            AutocamMod.LOG.error("autocam-log: writer thread failed", e);
        }
    }
}
