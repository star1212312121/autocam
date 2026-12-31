package com.seaz.wdmlib.client;

import com.seaz.wdmlib.render.Glow;
import com.seaz.wdmlib.render.SeeThrough;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import com.seaz.wdmlib.WdmLib;
import com.seaz.wdmlib.client.event.ClientEvents;
import com.seaz.wdmlib.client.model.BakedModel;
import com.seaz.wdmlib.client.model.CodeItemModel;
import com.seaz.wdmlib.client.model.ItemProperties;
import com.seaz.wdmlib.client.model.ItemTints;
import com.seaz.wdmlib.client.model.ObjModel;
import com.seaz.wdmlib.net.SimpleChannel;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

public final class WdmLibClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        SimpleChannel.startClient(ClientPlayNetworking::send,
                () -> Minecraft.getInstance().getConnection().registryAccess(),
                ClientPlayNetworking::canSend,
                (type, receiver) -> ClientPlayNetworking.registerGlobalReceiver(type,
                        (payload, context) -> receiver.accept(payload)));
        WdmLib.setClientRegistries(() -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            return connection == null ? null : connection.registryAccess();
        });
        ObjModel.register();
        BakedModel.register();
        ItemProperties.register();
        ItemTints.register();
        CodeItemModel.register();
        Glow.register();
        SeeThrough.register();
        ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> WdmLib.added(entity));
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> WdmLib.removed(entity));
        WdmLib.setClientLevel(() -> Minecraft.getInstance().level);
        ClientEvents.register();
        ClientCommands.register();
    }
}
