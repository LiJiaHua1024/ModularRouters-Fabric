package me.desht.modularrouters.client;

import me.desht.modularrouters.network.messages.*;
import me.desht.modularrouters.porting.network.handling.IPayloadContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ClientNetworkHandler {
    private ClientNetworkHandler() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(GuiSyncMessage.TYPE, (payload, context) ->
                context.client().execute(() -> GuiSyncMessage.handleData(payload, IPayloadContext.of(context.player()))));
        ClientPlayNetworking.registerGlobalReceiver(ItemBeamMessage.TYPE, (payload, context) ->
                context.client().execute(() -> ItemBeamMessage.handleData(payload, IPayloadContext.of(context.player()))));
        ClientPlayNetworking.registerGlobalReceiver(PushEntityMessage.TYPE, (payload, context) ->
                context.client().execute(() -> PushEntityMessage.handleData(payload, IPayloadContext.of(context.player()))));
        ClientPlayNetworking.registerGlobalReceiver(RouterUpgradesSyncMessage.TYPE, (payload, context) ->
                context.client().execute(() -> RouterUpgradesSyncMessage.handleData(payload, IPayloadContext.of(context.player()))));
        ClientPlayNetworking.registerGlobalReceiver(RouterSettingsMessage.TYPE, (payload, context) ->
                context.client().execute(() -> RouterSettingsMessage.handleData(payload, IPayloadContext.of(context.player()))));
    }
}
