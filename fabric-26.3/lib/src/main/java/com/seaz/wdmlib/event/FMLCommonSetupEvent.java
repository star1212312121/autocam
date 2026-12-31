package com.seaz.wdmlib.event;

/** Everything of the mod is registered. */
public final class FMLCommonSetupEvent extends Event {

    /** Fabric starts mods one after another, so the work can be done right away. */
    public void enqueueWork(Runnable work) {
        work.run();
    }
}
