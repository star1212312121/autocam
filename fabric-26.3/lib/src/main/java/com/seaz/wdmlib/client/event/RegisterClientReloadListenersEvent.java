package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import java.util.function.Consumer;
import net.minecraft.server.packs.resources.PreparableReloadListener;

public final class RegisterClientReloadListenersEvent extends Event {

    private final Consumer<PreparableReloadListener> registry;

    public RegisterClientReloadListenersEvent(Consumer<PreparableReloadListener> registry) {
        this.registry = registry;
    }

    public void registerReloadListener(PreparableReloadListener listener) {
        registry.accept(listener);
    }
}
