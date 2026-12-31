package com.seaz.wdmlib.event;

import com.seaz.wdmlib.event.TickEvent.Phase;
import com.seaz.wdmlib.data.PersistentData;
import com.seaz.wdmlib.data.UsernameCache;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.seaz.wdmlib.data.LoadedBlockEntity;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;

/** Turns what Fabric reports into the events of {@link MinecraftForge#EVENT_BUS}. */
public final class GameEvents {

    private static final EventBus BUS = MinecraftForge.EVENT_BUS;

    private GameEvents() {
    }

    public static void register() {
        registerServer();
        registerPlayers();
        registerClicks();
        LoadedBlockEntity.register();
    }

    private static void registerServer() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> BUS.post(new ServerStartingEvent(server)));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> BUS.post(new ServerStartedEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> BUS.post(new ServerStoppingEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BUS.post(new ServerStoppedEvent(server)));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                BUS.post(new OnDatapackSyncEvent(server.getPlayerList(), handler.getPlayer())));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) {
                BUS.post(new OnDatapackSyncEvent(server.getPlayerList(), null));
            }
        });
        ServerTickEvents.START_SERVER_TICK.register(
                server -> BUS.post(new TickEvent.ServerTickEvent(Phase.START, server)));
        ServerTickEvents.END_SERVER_TICK.register(
                server -> BUS.post(new TickEvent.ServerTickEvent(Phase.END, server)));
        ServerLevelEvents.LOAD.register((server, level) -> BUS.post(new LevelEvent.Load(level)));
        ServerLevelEvents.UNLOAD.register((server, level) -> BUS.post(new LevelEvent.Unload(level)));
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> BUS.post(new EntityLeaveLevelEvent(entity, level)));
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(
                (message, player, type) -> !BUS.post(new ServerChatEvent(player, message.signedContent())));
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, context, selection) -> BUS.post(new RegisterCommandsEvent(dispatcher, context, selection)));
    }

    private static void registerPlayers() {
        ServerPlayerEvents.JOIN.register(player -> {
            UsernameCache.joined(player.getUUID(), player.getGameProfile().name());
            BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
        });
        ServerPlayerEvents.LEAVE.register(player -> BUS.post(new PlayerEvent.PlayerLoggedOutEvent(player)));
        ServerPlayerEvents.COPY_FROM.register(
                (old, player, alive) -> {
                    PersistentData.copyAfterDeath(old, player);
                    BUS.post(new PlayerEvent.Clone(player, old, !alive));
                });
        ServerPlayerEvents.AFTER_RESPAWN.register(
                (old, player, alive) -> BUS.post(new PlayerEvent.PlayerRespawnEvent(player, alive)));
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(
                (player, from, to) -> BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(player, from.dimension(),
                        to.dimension())));
    }

    private static void registerClicks() {
        EntityTrackingEvents.START_TRACKING.register(
                (entity, player) -> BUS.post(new PlayerEvent.StartTracking(player, entity)));
        EntityTrackingEvents.STOP_TRACKING.register(
                (entity, player) -> BUS.post(new PlayerEvent.StopTracking(player, entity)));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            PlayerInteractEvent.EntityInteract event = new PlayerInteractEvent.EntityInteract(player, hand, entity);
            InteractionResult result = click(event);
            // on the client FAIL means: the server hears nothing about the entity, and the item is used next
            return event.wantsItemInstead() ? InteractionResult.FAIL : result;
        });
        UseItemCallback.EVENT.register((player, level, hand) ->
                click(new PlayerInteractEvent.RightClickItem(player, hand)));
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                clickBlock(new PlayerInteractEvent.RightClickBlock(player, hand, hit)));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, face) ->
                click(new PlayerInteractEvent.LeftClickBlock(player, hand, pos, face)));
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (!BUS.post(new BlockEvent.BreakEvent(level, pos, state, player))) {
                return true;
            }

            sendAgain(player, blockEntity);
            return false;
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                answer(BUS.post(new AttackEntityEvent(player, entity)), level.isClientSide(), InteractionResult.PASS));
    }

    /** The client already took the block away; it gets the block back by itself, but not what was in it. */
    private static void sendAgain(Player player, BlockEntity blockEntity) {
        if (blockEntity == null || !(player instanceof ServerPlayer viewer)) {
            return;
        }

        MinecraftServer server = viewer.level().getServer();
        Packet<?> packet = blockEntity.getUpdatePacket();

        if (packet != null) {
            server.schedule(new TickTask(server.getTickCount() + 2, () -> viewer.connection.send(packet)));
        }
    }

    private static InteractionResult clickBlock(PlayerInteractEvent.RightClickBlock event) {
        InteractionResult result = click(event);

        if (result == InteractionResult.PASS && event.isNothingLeft()) {
            return answer(true, event.getLevel().isClientSide(), InteractionResult.FAIL);
        }

        event.remember();
        return result;
    }

    private static InteractionResult click(PlayerInteractEvent event) {
        return answer(BUS.post(event), event.getLevel().isClientSide(), event.getCancellationResult());
    }

    /** To Fabric PASS means "go on", and on the client only SUCCESS still tells the server about the click. */
    private static InteractionResult answer(boolean canceled, boolean onClient, InteractionResult wanted) {
        if (!canceled) {
            return InteractionResult.PASS;
        }

        if (onClient) {
            return InteractionResult.SUCCESS;
        }

        return wanted == InteractionResult.PASS ? InteractionResult.FAIL : wanted;
    }
}
