package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.pose.PlayerPoses;
import com.seaz.wdmlib.event.EventBus;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.event.TickEvent;
import com.seaz.wdmlib.event.TickEvent.Phase;
import com.seaz.wdmlib.client.event.RenderLevelStageEvent.Stage;
import com.seaz.wdmlib.gui.HudOverlays;
import com.seaz.wdmlib.render.MultiBufferSource;
import com.seaz.wdmlib.WdmLib;
import com.seaz.wdmlib.data.LoadedBlockEntity;
import com.seaz.wdmlib.event.EntityLeaveLevelEvent;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents;
import com.seaz.wdmlib.event.LevelEvent;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/** Turns what Fabric reports on the client into the events of {@link MinecraftForge#EVENT_BUS}. */
public final class ClientEvents {

    private static final EventBus BUS = MinecraftForge.EVENT_BUS;

    private static final Stage[] IN_WORLD = {
        Stage.AFTER_ENTITIES, Stage.AFTER_BLOCK_ENTITIES, Stage.AFTER_TRANSLUCENT_BLOCKS, Stage.AFTER_PARTICLES
    };

    private static boolean inFrame;
    private static ClientLevel level;

    private ClientEvents() {
    }

    public static void frameStart() {
        inFrame = true;
        BUS.post(new TickEvent.RenderTickEvent(Phase.START, partialTick()));
    }

    /** Also called for frames that were skipped before they started. */
    public static void frameEnd() {
        if (inFrame) {
            inFrame = false;
            BUS.post(new TickEvent.RenderTickEvent(Phase.END, partialTick()));
        }
    }

    public static void beforeEntities(LevelRenderState state) {
        stage(Stage.AFTER_SKY, state, null);
    }

    /** The world and the hands are on the main target, the interface is not yet. */
    public static void afterLevel(LevelRenderState state) {
        stage(Stage.AFTER_LEVEL, state, null);
    }

    private static float partialTick() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
    }

    private static void levelChanged(ClientLevel next) {
        if (level == next) {
            return;
        }

        if (level != null) {
            BUS.post(new LevelEvent.Unload(level));
        }

        level = next;

        if (next != null) {
            BUS.post(new LevelEvent.Load(next));
        }
    }

    private static void stage(Stage stage, LevelRenderState level, MultiBufferSource buffers) {
        if (BUS.wants(RenderLevelStageEvent.class)) {
            BUS.post(new RenderLevelStageEvent(stage, level.cameraRenderState, partialTick(), buffers));
        }
    }

    /** The attack or the use key was pressed; true if a mod took the click for itself. */
    public static boolean clickCanceled(LocalPlayer player, boolean attack) {
        if (!BUS.wants(InputEvent.InteractionKeyMappingTriggered.class)) {
            return false;
        }

        InputEvent.InteractionKeyMappingTriggered event = new InputEvent.InteractionKeyMappingTriggered(attack);

        if (!BUS.post(event)) {
            return false;
        }

        if (event.shouldSwingHand()) {
            WdmLib.swing(player, InteractionHand.MAIN_HAND);
        }

        return true;
    }

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            if (BUS.wants(RenderLevelStageEvent.class)) {
                MultiBufferSource buffers = new MultiBufferSource(context.submitNodeCollector());

                for (Stage stage : IN_WORLD) {
                    stage(stage, context.levelState(), buffers);
                }

                buffers.endBatch();
            }
        });
        HudOverlays.registerBelowAll(WdmLib.MOD_ID, "before_hud", (minecraft, graphics, partialTick, width, height) -> {
            if (BUS.wants(RenderGuiEvent.Pre.class)) {
                BUS.post(new RenderGuiEvent.Pre(graphics, partialTick));
            }
        });
        HudOverlays.registerAboveAll(WdmLib.MOD_ID, "after_hud", (minecraft, graphics, partialTick, width, height) -> {
            if (BUS.wants(RenderGuiEvent.Post.class)) {
                BUS.post(new RenderGuiEvent.Post(graphics, partialTick));
            }
        });
        ClientPreAttackCallback.EVENT.register((client, player, clicks) -> clicks > 0 && clickCanceled(player, true));
        ClientTickEvents.START_CLIENT_TICK.register(client -> BUS.post(new TickEvent.ClientTickEvent(Phase.START)));
        ClientTickEvents.END_LEVEL_TICK.register(PlayerPoses::tick);
        ClientTickEvents.END_CLIENT_TICK.register(client -> BUS.post(new TickEvent.ClientTickEvent(Phase.END)));
        ClientPlayConnectionEvents.JOIN.register(
                (connection, sender, client) -> BUS.post(new ClientPlayerNetworkEvent.LoggingIn(client.player)));
        ClientPlayConnectionEvents.DISCONNECT.register(
                (connection, client) -> client.execute(() -> {
                    BUS.post(new ClientPlayerNetworkEvent.LoggingOut(client.player));
                    levelChanged(null);
                }));
        ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, at) -> LoadedBlockEntity.loaded(blockEntity));
        ClientBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, at) -> LoadedBlockEntity.unloaded(blockEntity));
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, next) -> levelChanged(next));
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, from) -> BUS.post(new EntityLeaveLevelEvent(entity, from)));
    }
}
