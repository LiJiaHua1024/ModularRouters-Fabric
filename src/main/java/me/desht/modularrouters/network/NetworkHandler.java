package me.desht.modularrouters.network;

import me.desht.modularrouters.network.messages.*;
import me.desht.modularrouters.porting.network.handling.IPayloadContext;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class NetworkHandler {
    public static void register() {
        registerClientboundType(GuiSyncMessage.TYPE, GuiSyncMessage.STREAM_CODEC);
        registerClientboundType(ItemBeamMessage.TYPE, ItemBeamMessage.STREAM_CODEC);
        registerClientboundType(PushEntityMessage.TYPE, PushEntityMessage.STREAM_CODEC);
        registerClientboundType(RouterUpgradesSyncMessage.TYPE, RouterUpgradesSyncMessage.STREAM_CODEC);
        registerClientboundType(RouterSettingsMessage.TYPE, RouterSettingsMessage.STREAM_CODEC);

        registerServerbound(FilterUpdateMessage.TYPE, FilterUpdateMessage.STREAM_CODEC);
        registerServerbound(BulkFilterUpdateMessage.TYPE, BulkFilterUpdateMessage.STREAM_CODEC);
        registerServerbound(ModuleFilterMessage.TYPE, ModuleFilterMessage.STREAM_CODEC);
        registerServerbound(ModuleSettingsMessage.TYPE, ModuleSettingsMessage.STREAM_CODEC);
        registerServerbound(OpenGuiMessage.TYPE, OpenGuiMessage.STREAM_CODEC);
        registerServerbound(SyncUpgradeSettingsMessage.TYPE, SyncUpgradeSettingsMessage.STREAM_CODEC);
        registerServerbound(ValidateModuleMessage.TYPE, ValidateModuleMessage.STREAM_CODEC);
        registerServerbound(RouterSettingsMessage.TYPE, RouterSettingsMessage.STREAM_CODEC);
    }

    private static <T extends CustomPacketPayload> void registerClientboundType(CustomPacketPayload.Type<T> type,
                                                                                StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        PayloadTypeRegistry.playS2C().register(type, codec);
    }

    private static <T extends CustomPacketPayload> void registerServerbound(CustomPacketPayload.Type<T> type,
                                                                            StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        PayloadTypeRegistry.playC2S().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                context.server().execute(() -> dispatchServerbound(payload, IPayloadContext.of(context.player()))));
    }

    private static void dispatchServerbound(CustomPacketPayload payload, IPayloadContext context) {
        if (payload instanceof FilterUpdateMessage message) FilterUpdateMessage.handleData(message, context);
        else if (payload instanceof BulkFilterUpdateMessage message) BulkFilterUpdateMessage.handleData(message, context);
        else if (payload instanceof ModuleFilterMessage message) ModuleFilterMessage.handleData(message, context);
        else if (payload instanceof ModuleSettingsMessage message) ModuleSettingsMessage.handleData(message, context);
        else if (payload instanceof OpenGuiMessage message) OpenGuiMessage.handleData(message, context);
        else if (payload instanceof SyncUpgradeSettingsMessage message) SyncUpgradeSettingsMessage.handleData(message, context);
        else if (payload instanceof ValidateModuleMessage message) ValidateModuleMessage.handleData(message, context);
        else if (payload instanceof RouterSettingsMessage message) RouterSettingsMessage.handleData(message, context);
    }
}
