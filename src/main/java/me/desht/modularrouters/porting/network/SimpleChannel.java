package me.desht.modularrouters.porting.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class SimpleChannel {
    private final ResourceLocation channelId;
    private final Map<Class<?>, Entry<?>> byClass = new HashMap<>();
    private final Map<Integer, Entry<?>> byId = new HashMap<>();
    private boolean receiversRegistered = false;

    public SimpleChannel(ResourceLocation channelId) {
        this.channelId = channelId;
    }

    public <MSG> void registerMessage(int index, Class<MSG> messageType,
                                      BiConsumer<MSG, FriendlyByteBuf> encoder,
                                      Function<FriendlyByteBuf, MSG> decoder,
                                      BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer,
                                      Optional<NetworkDirection> direction) {
        Entry<MSG> entry = new Entry<>(index, messageType, encoder, decoder, consumer, direction.orElse(null));
        byClass.put(messageType, entry);
        byId.put(index, entry);
        ensureReceivers();
    }

    private void ensureReceivers() {
        if (receiversRegistered) return;
        receiversRegistered = true;

        ServerPlayNetworking.registerGlobalReceiver(channelId, (server, player, handler, buf, responseSender) -> {
            int id = buf.readVarInt();
            Entry<?> entry = byId.get(id);
            if (entry == null) return;
            Object msg = entry.decoder.apply(buf);
            server.execute(() -> dispatch(entry, msg, player));
        });

        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ClientChannelBridge.registerClientReceiver(channelId, this);
        }
    }

    @SuppressWarnings("unchecked")
    <MSG> void dispatch(Entry<MSG> entry, Object msg, ServerPlayer sender) {
        NetworkEvent.Context ctx = new NetworkEvent.Context(sender, null);
        entry.consumer.accept((MSG) msg, () -> ctx);
    }

    void handleClientPacket(FriendlyByteBuf buf, java.util.concurrent.Executor executor) {
        int id = buf.readVarInt();
        Entry<?> entry = byId.get(id);
        if (entry == null) return;
        Object msg = entry.decoder.apply(buf);
        executor.execute(() -> dispatch(entry, msg, null));
    }

    @SuppressWarnings("unchecked")
    private <MSG> FriendlyByteBuf encode(MSG msg) {
        Entry<MSG> entry = (Entry<MSG>) byClass.get(msg.getClass());
        if (entry == null) {
            throw new IllegalArgumentException("Unregistered packet class: " + msg.getClass());
        }
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(entry.id);
        entry.encoder.accept(msg, buf);
        return buf;
    }

    public void sendToServer(Object msg) {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ClientChannelBridge.sendToServer(channelId, encode(msg));
        }
    }

    public void send(PacketDistributor.PacketTarget target, Object msg) {
        FriendlyByteBuf buf = encode(msg);
        target.send(channelId, buf);
    }

    public void sendTo(Object msg, ServerPlayer player) {
        ServerPlayNetworking.send(player, channelId, encode(msg));
    }

    public void sendToTrackingChunk(LevelChunk chunk, Object msg) {
        if (chunk.getLevel() instanceof ServerLevel serverLevel) {
            FriendlyByteBuf buf = encode(msg);
            try {
                for (ServerPlayer player : PlayerLookup.tracking(serverLevel, chunk.getPos())) {
                    ServerPlayNetworking.send(player, channelId, new FriendlyByteBuf(buf.copy()));
                }
            } finally {
                buf.release();
            }
        }
    }

    public void sendToNear(ServerLevel level, BlockPos pos, double radius, Object msg) {
        FriendlyByteBuf buf = encode(msg);
        try {
            for (ServerPlayer player : PlayerLookup.around(level, pos, radius)) {
                ServerPlayNetworking.send(player, channelId, new FriendlyByteBuf(buf.copy()));
            }
        } finally {
            buf.release();
        }
    }

    record Entry<MSG>(int id, Class<MSG> type, BiConsumer<MSG, FriendlyByteBuf> encoder,
                      Function<FriendlyByteBuf, MSG> decoder,
                      BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer,
                      NetworkDirection direction) {}
}
