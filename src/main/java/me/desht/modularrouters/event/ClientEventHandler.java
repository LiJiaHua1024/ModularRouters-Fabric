package me.desht.modularrouters.event;

import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.network.PacketHandler;
import me.desht.modularrouters.network.ValidateModuleMessage;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.world.InteractionResult;

public class ClientEventHandler {
    public static void register() {
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClientSide && player.getItemInHand(hand).getItem() instanceof ModuleItem) {
                PacketHandler.NETWORK.sendToServer(new ValidateModuleMessage(hand));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
    }

    public static void onClientTickEnd() {
        // handled in ModularRoutersClient
    }
}
