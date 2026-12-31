package com.seaz.wdmlib.config;

import com.seaz.wdmlib.event.Event;

/** News about a config file, on the bus of its mod. */
public abstract class ModConfigEvent extends Event {

    private final ModConfig config;

    private ModConfigEvent(ModConfig config) {
        this.config = config;
    }

    public ModConfig getConfig() {
        return config;
    }

    /** Read for the first time, or again for another world. */
    public static final class Loading extends ModConfigEvent {
        public Loading(ModConfig config) {
            super(config);
        }
    }

    /** Changed while in use. */
    public static final class Reloading extends ModConfigEvent {
        public Reloading(ModConfig config) {
            super(config);
        }
    }
}
