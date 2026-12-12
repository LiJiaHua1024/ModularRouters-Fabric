package me.desht.modularrouters.client;

import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.network.messages.ValidateModuleMessage;
import me.desht.modularrouters.porting.network.PacketDistributor;
import me.desht.modularrouters.util.Scheduler;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.world.InteractionResult;
import me.desht.modularrouters.client.ClientPacketDistributor;

public class ClientEventHandler {
    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Scheduler.client() != null) Scheduler.client().tick();
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClientSide && player.getItemInHand(hand).getItem() instanceof ModuleItem) {
                ClientPacketDistributor.sendToServer(new ValidateModuleMessage(hand));
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }
}
