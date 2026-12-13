package me.desht.modularrouters.porting.network;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import me.desht.modularrouters.porting.common.ServerLifecycleHooks;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public final class PacketDistributor {
    public interface PacketTarget {
        void send(ResourceLocation channelId, FriendlyByteBuf buf);
    }

    public record TargetPoint(@Nullable ServerPlayer excluded, double x, double y, double z, double r2, ResourceKey<Level> dim) {
        public TargetPoint(double x, double y, double z, double r2, ResourceKey<Level> dim) {
            this(null, x, y, z, r2, dim);
        }
    }

    public static final Distributor<ServerPlayer> PLAYER = playerSupplier -> (channelId, buf) -> {
        ServerPlayer player = playerSupplier.get();
        if (player == null) {
            buf.release();
            return;
        }
        ServerPlayNetworking.send(player, channelId, buf);
    };

    public static final Distributor<net.minecraft.world.entity.Entity> TRACKING_ENTITY = entitySupplier -> (channelId, buf) -> {
        try {
            net.minecraft.world.entity.Entity entity = entitySupplier.get();
            if (entity != null && entity.level() instanceof ServerLevel) {
                for (ServerPlayer player : PlayerLookup.tracking(entity)) {
                    ServerPlayNetworking.send(player, channelId, new FriendlyByteBuf(buf.copy()));
                }
            }
        } finally {
            buf.release();
        }
    };

    public static final Distributor<LevelChunk> TRACKING_CHUNK = chunkSupplier -> (channelId, buf) -> {
        try {
            LevelChunk chunk = chunkSupplier.get();
            if (chunk != null && chunk.getLevel() instanceof ServerLevel serverLevel) {
                for (ServerPlayer player : PlayerLookup.tracking(serverLevel, chunk.getPos())) {
                    ServerPlayNetworking.send(player, channelId, new FriendlyByteBuf(buf.copy()));
                }
            }
        } finally {
            buf.release();
        }
    };

    public static final Distributor<TargetPoint> NEAR = pointSupplier -> (channelId, buf) -> {
        try {
            TargetPoint pt = pointSupplier.get();
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (pt != null && server != null) {
                ServerLevel level = server.getLevel(pt.dim());
                if (level != null) {
                    for (ServerPlayer player : PlayerLookup.around(level, BlockPos.containing(pt.x(), pt.y(), pt.z()), pt.r2())) {
                        if (player != pt.excluded()) {
                            ServerPlayNetworking.send(player, channelId, new FriendlyByteBuf(buf.copy()));
                        }
                    }
                }
            }
        } finally {
            buf.release();
        }
    };

    @FunctionalInterface
    public interface Distributor<T> {
        PacketTarget with(Supplier<T> input);
    }
}
