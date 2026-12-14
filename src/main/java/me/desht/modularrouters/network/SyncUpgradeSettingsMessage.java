package me.desht.modularrouters.network;

import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.item.upgrade.SyncUpgrade;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import me.desht.modularrouters.porting.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Received on: SERVER
 *
 * Sent by client when a new tuning value is entered via Sync Upgrade GUI
 */
public class SyncUpgradeSettingsMessage {
    private final int tunedValue;
    private final InteractionHand hand;

    public SyncUpgradeSettingsMessage(int tunedValue, InteractionHand hand) {
        this.tunedValue = tunedValue;
        this.hand = hand;
    }

    public SyncUpgradeSettingsMessage(FriendlyByteBuf buf) {
        tunedValue = buf.readInt();
        int handOrdinal = buf.readVarInt();
        InteractionHand[] hands = InteractionHand.values();
        hand = handOrdinal >= 0 && handOrdinal < hands.length ? hands[handOrdinal] : null;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(tunedValue);
        buf.writeEnum(hand);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Player player = ctx.get().getSender();
            if (player != null && hand != null) {
                ItemStack held = player.getItemInHand(hand);
                if (held.getItem() instanceof SyncUpgrade) {
                    int maxTunedValue = Math.max(0, ConfigHolder.common.router.baseTickRate.get() - 1);
                    SyncUpgrade.setTunedValue(held, Math.max(0, Math.min(tunedValue, maxTunedValue)));
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }

}
