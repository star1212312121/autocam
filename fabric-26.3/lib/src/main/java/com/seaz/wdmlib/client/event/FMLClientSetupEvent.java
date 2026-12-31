package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;

/** Everything of the mod is registered, on a client. */
public final class FMLClientSetupEvent extends Event {

    public void enqueueWork(Runnable work) {
        work.run();
    }
}
