package com.seaz.wdmlib;

import com.seaz.wdmlib.client.event.EntityRenderersEvent;
import com.seaz.wdmlib.client.event.FMLClientSetupEvent;
import com.seaz.wdmlib.client.event.RegisterColorHandlersEvent;
import com.seaz.wdmlib.client.event.RegisterClientReloadListenersEvent;
import com.seaz.wdmlib.client.event.RegisterGuiOverlaysEvent;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import com.seaz.wdmlib.client.event.RegisterKeyMappingsEvent;
import com.seaz.wdmlib.client.event.RegisterParticleProvidersEvent;
import com.seaz.wdmlib.config.ModConfig;
import com.seaz.wdmlib.event.EntityAttributeCreationEvent;
import com.seaz.wdmlib.event.EntityAttributeModificationEvent;
import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.event.EventBus;
import com.seaz.wdmlib.event.FMLCommonSetupEvent;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The bus every Forge mod had for its own start: a mod's old registration methods are called through it. */
public final class ModBus {

    private static int reloadListeners;

    private static final Map<String, EventBus> ALL = new ConcurrentHashMap<>();

    private ModBus() {
    }

    public static EventBus of(String modId) {
        return ALL.computeIfAbsent(modId, id -> new EventBus());
    }

    /** The last thing a mod does in its main entry point. */
    public static void start(String modId) {
        of(modId).post(new EntityAttributeCreationEvent());
        of(modId).post(new EntityAttributeModificationEvent());
        ModConfig.modStarted(modId);
        of(modId).post(new FMLCommonSetupEvent());
    }

    /** The last thing a mod does in its client entry point. */
    public static void startClient(String modId) {
        EventBus bus = of(modId);
        bus.post(new RegisterKeyMappingsEvent());
        bus.post(new EntityRenderersEvent.RegisterLayerDefinitions());
        bus.post(new EntityRenderersEvent.RegisterRenderers());
        bus.post(new RegisterParticleProvidersEvent());
        bus.post(new RegisterGuiOverlaysEvent(modId));
        bus.post(new RegisterClientReloadListenersEvent(listener -> ResourceLoader.get(PackType.CLIENT_RESOURCES)
                .registerReloadListener(Identifier.fromNamespaceAndPath(modId, "reload_" + reloadListeners++), listener)));
        bus.post(new RegisterColorHandlersEvent.Block());
        bus.post(new RegisterColorHandlersEvent.Item());
        bus.post(new FMLClientSetupEvent());
    }

    /** For news that concerns every mod. */
    public static void postAll(Event event) {
        for (EventBus bus : ALL.values()) {
            bus.post(event);
        }
    }
}
