package com.seaz.wdmlib.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.seaz.wdmlib.WdmLib;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;

/** The last name of everybody who has ever joined, in Forge's file usernamecache.json. */
public final class UsernameCache {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Object WRITING = new Object();

    private static Map<UUID, String> names;

    private UsernameCache() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getGameDir().resolve("usernamecache.json");
    }

    private static synchronized Map<UUID, String> names() {
        if (names == null) {
            names = read();
        }

        return names;
    }

    private static Map<UUID, String> read() {
        Path file = file();

        if (Files.exists(file)) {
            try {
                Map<UUID, String> read = GSON.fromJson(Files.readString(file), new TypeToken<Map<UUID, String>>() {
                }.getType());

                if (read != null) {
                    return new HashMap<>(read);
                }
            } catch (IOException | JsonParseException e) {
                WdmLib.LOG.warn("{} cannot be read, starting a new one", file, e);
            }
        }

        return new HashMap<>();
    }

    public static synchronized Map<UUID, String> getMap() {
        return Collections.unmodifiableMap(new HashMap<>(names()));
    }

    public static synchronized boolean containsUUID(UUID id) {
        return names().containsKey(id);
    }

    public static synchronized String getLastKnownUsername(UUID id) {
        return names().get(id);
    }

    public static synchronized void joined(UUID id, String name) {
        if (!name.equals(names().put(id, name))) {
            String text = GSON.toJson(names);
            Thread.ofVirtual().start(() -> write(text));
        }
    }

    private static void write(String text) {
        synchronized (WRITING) {
            Path file = file();
            Path part = file.resolveSibling(file.getFileName() + ".tmp");

            try {
                Files.writeString(part, text);
                Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                WdmLib.LOG.warn("{} cannot be written", file, e);
            }
        }
    }
}
