package com.seaz.wdmlib.data;

import com.seaz.wdmlib.WdmLib;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * The files world/data/&lt;name&gt;.dat of the mods, laid out like in 1.20.1 so that an old world keeps its data.
 *
 * <p>Changed data is written whenever the game saves the world and when the server stops. The copy is made on the
 * server thread, the file is written by another one.
 */
public final class WorldData {

    private static final long STOP_WAIT_SECONDS = 20;

    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("wdmlib world data").daemon().factory());

    private static WorldData current;

    private final Path folder;
    private final Map<String, SavedData> loaded = new HashMap<>();

    private WorldData(Path folder) {
        this.folder = folder;
    }

    public static WorldData of(MinecraftServer server) {
        Path folder = server.getWorldPath(LevelResource.ROOT).resolve("data").normalize();

        if (current == null || !current.folder.equals(folder)) {
            current = new WorldData(folder);
        }

        return current;
    }

    @SuppressWarnings("unchecked")
    public <T extends SavedData> T computeIfAbsent(Function<CompoundTag, T> loader, Supplier<T> factory, String name) {
        SavedData known = loaded.get(name);

        if (known == null) {
            known = read(loader, factory, name);
            loaded.put(name, known);
        }

        return (T) known;
    }

    private <T extends SavedData> T read(Function<CompoundTag, T> loader, Supplier<T> factory, String name) {
        Path file = file(name);

        if (!Files.exists(file)) {
            return factory.get();
        }

        try {
            CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            return loader.apply(root.getCompoundOrEmpty("data"));
        } catch (IOException | RuntimeException e) {
            keepUnreadable(file, e);
            return factory.get();
        }
    }

    /** The next save would overwrite the file, so a copy stays beside it. */
    private static void keepUnreadable(Path file, Exception reason) {
        Path copy = file.resolveSibling(file.getFileName() + ".unreadable-" + System.currentTimeMillis());

        try {
            Files.copy(file, copy);
            WdmLib.LOG.error("{} could not be read, kept a copy as {}", file, copy.getFileName(), reason);
        } catch (IOException e) {
            WdmLib.LOG.error("{} could not be read and not be copied", file, e);
        }
    }

    private Path file(String name) {
        return folder.resolve(name + ".dat");
    }

    /** Writes what changed since the last time. */
    public static void saveAll() {
        if (current != null) {
            current.loaded.forEach(current::save);
        }
    }

    private void save(String name, SavedData data) {
        try {
            Files.createDirectories(folder);
            data.save(file(name).toFile());
        } catch (IOException | RuntimeException e) {
            WdmLib.LOG.error("{} could not be saved", name, e);
        }
    }

    static void write(Path file, SavedData data) {
        CompoundTag root = new CompoundTag();
        root.put("data", data.save(new CompoundTag()));
        NbtUtils.addCurrentDataVersion(root);
        data.setDirty(false);

        WRITER.execute(() -> {
            try {
                Path part = file.resolveSibling(file.getFileName() + ".tmp");
                NbtIo.writeCompressed(root, part);
                Files.move(part, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                data.setDirty();
                WdmLib.LOG.error("{} could not be written, trying again at the next save", file, e);
            }
        });
    }

    /** The last save before the mods are told that the server has stopped. */
    public static void serverStopping() {
        saveAll();
        waitForWriter();
    }

    public static void serverStopped() {
        serverStopping();
        current = null;
    }

    private static void waitForWriter() {
        try {
            WRITER.submit(() -> {
            }).get(STOP_WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            WdmLib.LOG.error("world data was still being written when the server stopped", e);
        }
    }
}
