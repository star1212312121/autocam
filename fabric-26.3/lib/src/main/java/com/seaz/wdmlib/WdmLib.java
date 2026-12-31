package com.seaz.wdmlib;

import com.seaz.wdmlib.data.IEntityAdditionalSpawnData;
import com.seaz.wdmlib.data.WorldEntity;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.commands.arguments.GameProfileArgument;
import java.util.Collection;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.authlib.GameProfile;
import com.seaz.wdmlib.client.RiderInput;
import com.seaz.wdmlib.config.ModConfig;
import com.seaz.wdmlib.data.WorldData;
import com.seaz.wdmlib.event.BuildCreativeModeTabContentsEvent;
import com.seaz.wdmlib.event.GameEvents;
import com.seaz.wdmlib.net.NetworkDirection;
import com.seaz.wdmlib.net.PacketDistributor;
import com.seaz.wdmlib.net.SimpleChannel;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared base of the WDM mods on Fabric 26.3: configs, registration, messages. Nested in every mod's jar. */
public final class WdmLib implements ModInitializer {

    public static final String MOD_ID = "wdmlib";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    private static final float INPUT_LOSS = 0.98F;
    private static final long CHECK_MILLIS = 2_000L;
    private static final int MAX_CONFIG_CHARS = 1 << 20;

    private static SimpleChannel channel;
    private static volatile MinecraftServer server;
    private static volatile Supplier<RegistryAccess> clientRegistries = () -> null;
    private static volatile Supplier<Level> clientLevel = () -> null;

    /** A SERVER config, sent to every client that joins. */
    private record ConfigMessage(String modId, String fileName, String text) {

        void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(modId);
            buffer.writeUtf(fileName);
            buffer.writeUtf(text, MAX_CONFIG_CHARS);
        }

        static ConfigMessage read(FriendlyByteBuf buffer) {
            return new ConfigMessage(buffer.readUtf(), buffer.readUtf(), buffer.readUtf(MAX_CONFIG_CHARS));
        }
    }

    /** What an entity adds to its spawn packet. */
    private record SpawnMessage(int entity, byte[] data) {

        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(entity);
            buffer.writeByteArray(data);
        }

        static SpawnMessage read(FriendlyByteBuf buffer) {
            return new SpawnMessage(buffer.readVarInt(), buffer.readByteArray());
        }

        void handle() {
            Level level = clientLevel.get();

            if (level != null && level.getEntity(entity) instanceof IEntityAdditionalSpawnData waiting) {
                waiting.readSpawnData(new FriendlyByteBuf(Unpooled.wrappedBuffer(data)));
            }
        }
    }

    @Override
    public void onInitialize() {
        channel = new SimpleChannel(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        channel.registerMessage(0, ConfigMessage.class, ConfigMessage::write, ConfigMessage::read,
                (message, context) -> ModConfig.acceptFromServer(message.modId(), message.fileName(), message.text()),
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        channel.registerMessage(1, SpawnMessage.class, SpawnMessage::write, SpawnMessage::read,
                (message, context) -> message.handle(), Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> added(entity));
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> removed(entity));

        ServerLifecycleEvents.SERVER_STARTING.register(starting -> {
            server = starting;
            ModConfig.serverStarting(starting);
        });
        CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((tab, output) -> BuiltInRegistries.CREATIVE_MODE_TAB
                .getResourceKey(tab)
                .ifPresent(key -> ModBus.postAll(new BuildCreativeModeTabContentsEvent(key, output))));
        // between the two: the mods find their configs at the start and still have their data at the end
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> WorldData.serverStopping());
        GameEvents.register();
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> {
            WorldData.serverStopped();
            ModConfig.serverStopped();
            server = null;
        });
        ServerLifecycleEvents.AFTER_SAVE.register((saved, flush, force) -> WorldData.saveAll());
        ServerPlayConnectionEvents.JOIN.register((connection, sender, joined) -> {
            for (ModConfig config : ModConfig.serverConfigs()) {
                channel.send(PacketDistributor.PLAYER.with(connection::getPlayer),
                        new ConfigMessage(config.getModId(), config.getFileName(), config.asText()));
            }
        });

        Thread.ofPlatform().name("wdmlib config watcher").daemon().start(WdmLib::watchConfigs);
    }

    private static void watchConfigs() {
        while (true) {
            try {
                Thread.sleep(CHECK_MILLIS);
            } catch (InterruptedException e) {
                return;
            }

            ModConfig.checkFiles();
        }
    }

    /** The running server, also the built-in one; null on a client that joined another server. */
    public static MinecraftServer server() {
        return server;
    }

    /** The registries of the running server, or on a client of the server it is connected to. */
    public static RegistryAccess registries() {
        MinecraftServer running = server;
        RegistryAccess found = running == null ? clientRegistries.get() : running.registryAccess();

        if (found == null) {
            throw new IllegalStateException("not in a world");
        }

        return found;
    }

    public static void setClientLevel(Supplier<Level> source) {
        clientLevel = source;
    }

    public static void added(Entity entity) {
        if (entity instanceof WorldEntity listening) {
            listening.onAddedToWorld();
        }
    }

    public static void removed(Entity entity) {
        if (entity instanceof WorldEntity listening) {
            listening.onRemovedFromWorld();
        }
    }

    @SuppressWarnings("unchecked")
    public static Packet<ClientGamePacketListener> spawnData(Entity entity, IEntityAdditionalSpawnData more) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        more.writeSpawnData(buffer);
        byte[] data = new byte[buffer.readableBytes()];
        buffer.readBytes(data);
        return (Packet<ClientGamePacketListener>) channel.toVanillaPacket(
                new SpawnMessage(entity.getId(), data), NetworkDirection.PLAY_TO_CLIENT);
    }

    public static void setClientRegistries(Supplier<RegistryAccess> source) {
        clientRegistries = source;
    }

    /** The answer to a click that both sides handle: the hand swings on the client, the server only takes it. */
    public static InteractionResult sided(boolean client) {
        return client ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /** For code that names client classes: on a server they are never loaded. */
    public static void onClient(Runnable work) {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            work.run();
        }
    }

    /** A sound only this player hears, at their own position. */
    public static void playTo(ServerPlayer player, SoundEvent sound, SoundSource source, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), source,
                player.getX(), player.getY(), player.getZ(), volume, pitch, player.getRandom().nextLong()));
    }

    public static void playTo(ServerPlayer player, Holder<SoundEvent> sound, SoundSource source, float volume,
                              float pitch) {
        playTo(player, sound.value(), source, volume, pitch);
    }

    /** Above the hotbar or in the chat. */
    public static void message(Player player, Component text, boolean aboveHotbar) {
        if (aboveHotbar) {
            player.sendOverlayMessage(text);
        } else {
            player.sendSystemMessage(text);
        }
    }

    public static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z, float yRot,
                                float xRot) {
        player.teleportTo(level, x, y, z, Set.of(), yRot, xRot, true);
    }

    /** The old operator level 0 to 4. */
    public static boolean hasPermissions(PermissionSet permissions, int level) {
        return level <= 0 || permissions.hasPermission(
                new Permission.HasCommandLevel(PermissionLevel.byId(Math.min(level, 4))));
    }

    public static boolean hasPermissions(Player player, int level) {
        return hasPermissions(player.permissions(), level);
    }

    public static boolean hasPermissions(CommandSourceStack source, int level) {
        return hasPermissions(source.permissions(), level);
    }

    /** The arm swings for everyone who sees the entity. */
    public static void swing(LivingEntity entity, InteractionHand hand) {
        swing(entity, hand, false);
    }

    public static void swing(LivingEntity entity, InteractionHand hand, boolean forItselfToo) {
        entity.swing(hand, entity.getItemInHand(hand).getInteractAnimation(), forItselfToo);
    }

    /** The old player.zza of someone who steers: forward 1, back -1, times 0.98. Also right on the server. */
    public static float forward(LivingEntity entity) {
        Input keys = keys(entity);
        return INPUT_LOSS * ((keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0));
    }

    /** The old player.xxa: left 1, right -1, times 0.98. */
    public static float sideways(LivingEntity entity) {
        Input keys = keys(entity);
        return INPUT_LOSS * ((keys.left() ? 1 : 0) - (keys.right() ? 1 : 0));
    }

    private static Input keys(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            return player.getLastClientInput();
        }

        return entity.level().isClientSide() ? RiderInput.of(entity) : Input.EMPTY;
    }

    public static void drop(Player player, ItemStack stack) {
        player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    public static void closeContainer(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.closeContainer();
        }
    }

    /** Into the inventory, or to the ground when it is full. */
    public static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, Prediction.SERVER_ONLY);
        }
    }

    /** The players a command names; the game itself only hands out their names and ids. */
    public static Collection<GameProfile> profiles(CommandContext<CommandSourceStack> context, String argument)
            throws CommandSyntaxException {
        return GameProfileArgument.getGameProfiles(context, argument).stream()
                .map(one -> new GameProfile(one.id(), one.name()))
                .toList();
    }
}
