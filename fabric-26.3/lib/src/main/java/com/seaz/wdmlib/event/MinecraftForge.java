package com.seaz.wdmlib.event;

/** Keeps the old name, so that the mods can go on writing MinecraftForge.EVENT_BUS. */
public final class MinecraftForge {

    public static final EventBus EVENT_BUS = new EventBus();

    private MinecraftForge() {
    }
}
