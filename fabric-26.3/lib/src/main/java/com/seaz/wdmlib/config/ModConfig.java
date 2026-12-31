package com.seaz.wdmlib.config;

import com.seaz.wdmlib.ModBus;
import com.seaz.wdmlib.WdmLib;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** One config file, under the name and in the folder Forge used: config, or serverconfig in the world. */
public final class ModConfig {

    /** Same meaning as in Forge: CLIENT is only read on clients, SERVER belongs to the world and is sent to clients. */
    public enum Type {
        COMMON,
        CLIENT,
        SERVER;

        public String extension() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final List<ModConfig> ALL = new CopyOnWriteArrayList<>();

    private final String modId;
    private final Type type;
    private final ForgeConfigSpec spec;
    private final String fileName;
    private final List<Consumer<ModConfig>> listeners = new CopyOnWriteArrayList<>();
    private volatile Path file;
    private volatile long lastModified;
    private String problem = "";
    private boolean started;
    private boolean told;

    private ModConfig(String modId, Type type, ForgeConfigSpec spec, String fileName) {
        this.modId = modId;
        this.type = type;
        this.spec = spec;
        this.fileName = fileName;
        spec.onSave(this::save);
    }

    public static ModConfig register(String modId, Type type, ForgeConfigSpec spec) {
        return register(modId, type, spec, modId + "-" + type.extension() + ".toml");
    }

    public static ModConfig register(String modId, Type type, ForgeConfigSpec spec, String fileName) {
        ModConfig config = new ModConfig(modId, type, spec, fileName);
        ALL.add(config);

        if (type == Type.COMMON || type == Type.CLIENT && isClient()) {
            config.open(FabricLoader.getInstance().getConfigDir().resolve(fileName));
        }

        return config;
    }

    private static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    /** Runs after every load, also when the file was changed on disk or came from the server. */
    public ModConfig onLoad(Consumer<ModConfig> listener) {
        listeners.add(listener);
        listener.accept(this);
        return this;
    }

    public String getModId() {
        return modId;
    }

    public Type getType() {
        return type;
    }

    public ForgeConfigSpec getSpec() {
        return spec;
    }

    public String getFileName() {
        return fileName;
    }

    public Path getFullPath() {
        return file;
    }

    /** Why the last {@link #reload} answered false. */
    public String getProblem() {
        return problem;
    }

    /** Reads the file again; false if it is missing or cannot be read, and then the old values stay. */
    public boolean reload() {
        Path path = file;

        if (path == null) {
            return false;
        }

        try {
            lastModified = Files.getLastModifiedTime(path).toMillis();
            boolean complete = spec.read(Files.readString(path));

            if (!complete) {
                WdmLib.LOG.info("{}: missing or wrong values were set to their defaults", path);
                save();
            }
        } catch (IOException | IllegalArgumentException e) {
            problem = e.getMessage();
            WdmLib.LOG.warn("cannot read {}: {}", path, problem);
            return false;
        }

        tellListeners();
        return true;
    }

    /** Reads the files of a mod again; true if there was one and all could be read. */
    public static boolean reload(String modId, Type type) {
        boolean found = false;

        for (ModConfig config : ALL) {
            if (config.modId.equals(modId) && config.type == type) {
                if (!config.reload()) {
                    return false;
                }

                found = true;
            }
        }

        return found;
    }

    private void open(Path path) {
        file = path;

        if (!Files.exists(path)) {
            spec.reset();
            save();
            tellListeners();
            return;
        }

        if (!reload()) {
            keepBroken(path);
            spec.reset();
            save();
            tellListeners();
        }
    }

    /** A file with a typing mistake is set aside, never thrown away. */
    private static void keepBroken(Path path) {
        try {
            Files.copy(path, path.resolveSibling(path.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            WdmLib.LOG.warn("cannot back up {}", path, e);
        }
    }

    private void save() {
        Path path = file;

        if (path == null) {
            return;
        }

        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, spec.write());
            lastModified = Files.getLastModifiedTime(path).toMillis();
        } catch (IOException e) {
            WdmLib.LOG.warn("cannot write {}", path, e);
        }
    }

    private void tellListeners() {
        listeners.forEach(listener -> listener.accept(this));

        if (told) {
            ModBus.of(modId).post(new ModConfigEvent.Reloading(this));
        } else if (started || type == Type.SERVER) {
            told = true;
            ModBus.of(modId).post(new ModConfigEvent.Loading(this));
        }
    }

    /** The mod has said what it listens to: it hears of the files that were read before that. */
    public static void modStarted(String modId) {
        for (ModConfig config : ALL) {
            if (config.modId.equals(modId)) {
                config.started = true;

                if (config.file != null && !config.told) {
                    config.told = true;
                    ModBus.of(modId).post(new ModConfigEvent.Loading(config));
                }
            }
        }
    }

    /** The world's own files are opened when its server starts and let go when it stops. */
    public static void serverStarting(MinecraftServer server) {
        Path folder = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig");

        for (ModConfig config : ALL) {
            if (config.type == Type.SERVER) {
                config.open(folder.resolve(config.fileName));
            }
        }
    }

    public static void serverStopped() {
        for (ModConfig config : ALL) {
            if (config.type == Type.SERVER) {
                config.file = null;
                config.told = false;
            }
        }
    }

    /** What a joining client has to know. */
    public static List<ModConfig> serverConfigs() {
        return ALL.stream().filter(config -> config.type == Type.SERVER && config.file != null).toList();
    }

    public String asText() {
        return spec.write();
    }

    /** Client side: takes over the server's values for as long as the client is connected. */
    public static void acceptFromServer(String modId, String fileName, String text) {
        for (ModConfig config : ALL) {
            if (config.type == Type.SERVER && config.file == null && config.modId.equals(modId)
                    && config.fileName.equals(fileName)) {
                config.spec.read(text);
                config.tellListeners();
            }
        }
    }

    /** Called about every two seconds: files edited by hand take effect without a restart, as they did with Forge. */
    public static void checkFiles() {
        for (ModConfig config : ALL) {
            Path path = config.file;

            try {
                if (path != null && Files.getLastModifiedTime(path).toMillis() != config.lastModified) {
                    WdmLib.LOG.info("{} was changed, reading it again", path);
                    config.reload();
                }
            } catch (IOException e) {
                // the editor may be replacing the file right now; the next check will see it
            }
        }
    }
}
