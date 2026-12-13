package me.desht.modularrouters.porting.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

final class ClientChannelBridge {
    private ClientChannelBridge() {
    }

    static void registerClientReceiver(ResourceLocation channelId, SimpleChannel channel) {
        ClientPlayNetworking.registerGlobalReceiver(channelId, (client, handler, buf, responseSender) ->
                channel.handleClientPacket(buf, client));
    }

    static void sendToServer(ResourceLocation channelId, FriendlyByteBuf buf) {
        ClientPlayNetworking.send(channelId, buf);
    }
}
