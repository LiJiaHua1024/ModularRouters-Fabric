package me.desht.modularrouters.network;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.client.util.ClientUtil;
import me.desht.modularrouters.core.ModBlockEntities;
import me.desht.modularrouters.logic.RouterRedstoneBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import me.desht.modularrouters.porting.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Received on: BOTH
 *
 * Sent by client to update router settings from GUI
 * Sent by server to sync router settings when GUI is opened
 */
public class RouterSettingsMessage {
    private final boolean ecoMode;
    private final RouterRedstoneBehaviour redstoneBehaviour;
    private final ModularRouterBlockEntity.EnergyDirection energyDirection;
    private final BlockPos pos;

    public RouterSettingsMessage(ModularRouterBlockEntity router) {
        this.pos = router.getBlockPos();
        this.redstoneBehaviour = router.getRedstoneBehaviour();
        this.ecoMode = router.getEcoMode();
        this.energyDirection = router.getEnergyDirection();
    }

    RouterSettingsMessage(FriendlyByteBuf buffer) {
        pos = buffer.readBlockPos();
        int redstoneOrdinal = buffer.readByte();
        RouterRedstoneBehaviour[] redstoneValues = RouterRedstoneBehaviour.values();
        redstoneBehaviour = redstoneOrdinal >= 0 && redstoneOrdinal < redstoneValues.length ? redstoneValues[redstoneOrdinal] : null;
        ecoMode = buffer.readBoolean();
        int energyOrdinal = buffer.readVarInt();
        ModularRouterBlockEntity.EnergyDirection[] energyValues = ModularRouterBlockEntity.EnergyDirection.values();
        energyDirection = energyOrdinal >= 0 && energyOrdinal < energyValues.length ? energyValues[energyOrdinal] : null;
    }

    public void toBytes(FriendlyByteBuf byteBuf) {
        byteBuf.writeBlockPos(pos);
        byteBuf.writeByte(redstoneBehaviour.ordinal());
        byteBuf.writeBoolean(ecoMode);
        byteBuf.writeEnum(energyDirection);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            if (redstoneBehaviour == null || energyDirection == null) {
                return;
            }
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) {
                Level level = sender.level();
                if (!level.isLoaded(pos)) {
                    return;
                }
                level.getBlockEntity(pos, ModBlockEntities.MODULAR_ROUTER.get()).ifPresent(router -> {
                    if (router.canPlayerAccess(sender)) {
                        apply(router);
                    }
                });
            } else {
                Level level = ClientUtil.theClientWorld();
                if (level != null && level.isLoaded(pos)) {
                    level.getBlockEntity(pos, ModBlockEntities.MODULAR_ROUTER.get()).ifPresent(this::apply);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private void apply(ModularRouterBlockEntity router) {
        router.setRedstoneBehaviour(redstoneBehaviour);
        router.setEcoMode(ecoMode);
        router.setEnergyDirection(energyDirection);
    }
}
