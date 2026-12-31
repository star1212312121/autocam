package com.seaz.wdmlib.net;

import com.seaz.wdmlib.WdmLib;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Forge's SimpleChannel on top of Fabric's payloads: one payload per channel, holding the message number and its bytes.
 * Messages are written at the moment of sending, so later changes to the object do not matter.
 */
public final class SimpleChannel {

    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final List<SimpleChannel> ALL = new ArrayList<>();

    /** Set on clients only. */
    private static Consumer<CustomPacketPayload> clientSender = payload -> {
        throw new IllegalStateException("only a client can send to the server");
    };
    private static Supplier<RegistryAccess> clientRegistries = () -> null;
    private static Predicate<CustomPacketPayload.Type<Bytes>> clientServerKnows;

    private final CustomPacketPayload.Type<Bytes> type;
    private final Map<Integer, Message<?>> byNumber = new HashMap<>();
    private final Map<Class<?>, Message<?>> byClass = new HashMap<>();

    private record Message<M>(int number, BiConsumer<M, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, M> decoder,
                              BiConsumer<M, Supplier<NetworkEvent.Context>> handler) {

        void handle(FriendlyByteBuf data, NetworkEvent.Context context) {
            handler.accept(decoder.apply(data), () -> context);
        }
    }

    /** The payload that travels. */
    public record Bytes(CustomPacketPayload.Type<Bytes> type, byte[] data) implements CustomPacketPayload {
    }

    public SimpleChannel(Identifier name) {
        type = new CustomPacketPayload.Type<>(name);
        StreamCodec<FriendlyByteBuf, Bytes> codec = StreamCodec.of(
                (buffer, payload) -> buffer.writeBytes(payload.data()),
                buffer -> {
                    byte[] data = new byte[buffer.readableBytes()];
                    buffer.readBytes(data);
                    return new Bytes(type, data);
                });
        PayloadTypeRegistry.serverboundPlay().registerLarge(type, codec, MAX_BYTES);
        PayloadTypeRegistry.clientboundPlay().registerLarge(type, codec, MAX_BYTES);
        ServerPlayNetworking.registerGlobalReceiver(type,
                (payload, context) -> receive(payload.data(), context.player(), context.player().registryAccess()));
        ALL.add(this);
    }

    public <M> void registerMessage(int number, Class<M> kind, BiConsumer<M, FriendlyByteBuf> encoder,
                                    Function<FriendlyByteBuf, M> decoder,
                                    BiConsumer<M, Supplier<NetworkEvent.Context>> handler) {
        registerMessage(number, kind, encoder, decoder, handler, Optional.empty());
    }

    /** A message that arrives from the wrong side is dropped. */
    public <M> void registerMessage(int number, Class<M> kind, BiConsumer<M, FriendlyByteBuf> encoder,
                                    Function<FriendlyByteBuf, M> decoder,
                                    BiConsumer<M, Supplier<NetworkEvent.Context>> handler,
                                    Optional<NetworkDirection> direction) {
        BiConsumer<M, Supplier<NetworkEvent.Context>> checked = (message, context) -> {
            if (direction.isEmpty() || direction.get() == context.get().getDirection()) {
                handler.accept(message, context);
            } else {
                WdmLib.LOG.warn("{}: {} came from the wrong side, ignored", type.id(), kind.getSimpleName());
            }
        };
        Message<M> message = new Message<>(number, encoder, decoder, checked);
        byNumber.put(number, message);
        byClass.put(kind, message);
    }

    public <M> Builder<M> messageBuilder(Class<M> kind, int number, NetworkDirection direction) {
        return new Builder<>(kind, number, direction);
    }

    /** The other way to write {@link #registerMessage}. */
    public final class Builder<M> {

        private final Class<M> kind;
        private final int number;
        private final NetworkDirection direction;
        private BiConsumer<M, FriendlyByteBuf> encoder;
        private Function<FriendlyByteBuf, M> decoder;
        private BiConsumer<M, Supplier<NetworkEvent.Context>> handler;

        private Builder(Class<M> kind, int number, NetworkDirection direction) {
            this.kind = kind;
            this.number = number;
            this.direction = direction;
        }

        public Builder<M> encoder(BiConsumer<M, FriendlyByteBuf> encoder) {
            this.encoder = encoder;
            return this;
        }

        public Builder<M> decoder(Function<FriendlyByteBuf, M> decoder) {
            this.decoder = decoder;
            return this;
        }

        public Builder<M> consumerMainThread(BiConsumer<M, Supplier<NetworkEvent.Context>> handler) {
            this.handler = handler;
            return this;
        }

        /** Fabric hands every message over on the main thread, so this is the same. */
        public Builder<M> consumerNetworkThread(BiConsumer<M, Supplier<NetworkEvent.Context>> handler) {
            return consumerMainThread(handler);
        }

        public void add() {
            registerMessage(number, kind, encoder, decoder, handler, Optional.of(direction));
        }
    }

    /** On a client: the server it is on has this channel, so it has the mod. */
    public boolean isRemotePresent() {
        return clientServerKnows != null && clientServerKnows.test(type);
    }

    public void sendToServer(Object message) {
        clientSender.accept(pack(message, clientRegistries.get()));
    }

    public void send(PacketDistributor.PacketTarget target, Object message) {
        Bytes payload = null;

        for (ServerPlayer player : target.players()) {
            if (!ServerPlayNetworking.canSend(player, type)) {
                continue;
            }

            if (payload == null) {
                payload = pack(message, player.registryAccess());
            }

            ServerPlayNetworking.send(player, payload);
        }
    }

    /** For code that sends packets by itself; server to client only. */
    public Packet<?> toVanillaPacket(Object message, NetworkDirection direction) {
        if (direction != NetworkDirection.PLAY_TO_CLIENT) {
            throw new IllegalArgumentException("use sendToServer");
        }

        return ServerPlayNetworking.createClientboundPacket(pack(message, WdmLib.server().registryAccess()));
    }

    @SuppressWarnings("unchecked")
    private Bytes pack(Object message, RegistryAccess registries) {
        Message<Object> kind = (Message<Object>) byClass.get(message.getClass());

        if (kind == null) {
            throw new IllegalArgumentException(message.getClass() + " is not a message of " + type.id());
        }

        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);

        try {
            buffer.writeVarInt(kind.number());
            kind.encoder().accept(message, buffer);
            return new Bytes(type, ByteBufUtil.getBytes(buffer));
        } finally {
            buffer.release();
        }
    }

    private void receive(byte[] data, ServerPlayer sender, RegistryAccess registries) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), registries);
        Message<?> message = byNumber.get(buffer.readVarInt());

        if (message == null) {
            WdmLib.LOG.warn("{}: unknown message, are both sides on the same version?", type.id());
            return;
        }

        message.handle(buffer, new NetworkEvent.Context(sender));
    }

    /** Called once by the client part of the library, after every mod has made its channels. */
    public static void startClient(Consumer<CustomPacketPayload> sender, Supplier<RegistryAccess> registries,
                                   Predicate<CustomPacketPayload.Type<Bytes>> serverKnows,
                                   BiConsumer<CustomPacketPayload.Type<Bytes>, Consumer<Bytes>> receiver) {
        clientSender = sender;
        clientRegistries = registries;
        clientServerKnows = serverKnows;

        for (SimpleChannel channel : ALL) {
            receiver.accept(channel.type,
                    payload -> channel.receive(payload.data(), null, registries.get()));
        }
    }
}
