package me.desht.modularrouters.network.messages;

import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.item.smartfilter.BulkItemFilter;
import me.desht.modularrouters.item.smartfilter.InspectionFilter;
import me.desht.modularrouters.item.smartfilter.ModFilter;
import me.desht.modularrouters.item.smartfilter.RegexFilter;
import me.desht.modularrouters.item.smartfilter.SmartFilterItem;
import me.desht.modularrouters.item.smartfilter.TagFilter;
import me.desht.modularrouters.logic.filter.matchers.InspectionMatcher.ComparisonList;
import me.desht.modularrouters.util.MFLocator;
import me.desht.modularrouters.util.MiscUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import me.desht.modularrouters.porting.network.PacketDistributor;
import me.desht.modularrouters.porting.network.handling.IPayloadContext;

/**
 * Received on: SERVER
 * <p>
 * Sent by client when most filters (not the bulk filter) are updated client-side
 * The filter could be in a player's hand, or in a module (which may or may not be in a router...)
 */
public record FilterUpdateMessage(MFLocator locator, ItemStack newFilterStack) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FilterUpdateMessage> TYPE = new CustomPacketPayload.Type<>(MiscUtil.RL("filter_update"));

    public static final StreamCodec<RegistryFriendlyByteBuf,FilterUpdateMessage> STREAM_CODEC = StreamCodec.composite(
            MFLocator.STREAM_CODEC, FilterUpdateMessage::locator,
            ItemStack.STREAM_CODEC, FilterUpdateMessage::newFilterStack,
            FilterUpdateMessage::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(FilterUpdateMessage message, IPayloadContext context) {
        ServerPlayer player = (ServerPlayer) context.player();
        MFLocator locator = message.locator();
        ItemStack filterStack = locator.getTargetItem(player);

        boolean permitted = locator.getRouter(player.level())
                .map(router -> router.canPlayerAccess(player))
                .orElse(true);
        if (permitted && filterStack.getItem() instanceof SmartFilterItem && filterStack.getItem() == message.newFilterStack.getItem()) {
            ItemStack replacement = sanitiseFilterUpdate(filterStack, message.newFilterStack());
            if (replacement != null) {
                locator.setFilterStack(player, replacement);
                PacketDistributor.sendToPlayer(player, new GuiSyncMessage(replacement));
            }
        }
    }

    private static ItemStack sanitiseFilterUpdate(ItemStack original, ItemStack clientStack) {
        if (original.getItem() instanceof BulkItemFilter || original.getItem() != clientStack.getItem()) {
            return null;
        }

        ItemStack updated = new ItemStack(original.getItem(), original.getCount());
        if (original.getItem() instanceof ModFilter || original.getItem() instanceof TagFilter || original.getItem() instanceof RegexFilter) {
            List<String> strings = clientStack.getOrDefault(ModDataComponents.FILTER_STRINGS.get(), List.of());
            if (strings.size() > ModFilter.MAX_SIZE || strings.stream().anyMatch(string -> string.length() > 256)) {
                return null;
            }
            updated.set(ModDataComponents.FILTER_STRINGS.get(), List.copyOf(strings));
            return updated;
        }
        if (original.getItem() instanceof InspectionFilter) {
            ComparisonList comparisons = clientStack.get(ModDataComponents.COMPARISON_LIST.get());
            if (comparisons == null || comparisons.items().size() > InspectionFilter.MAX_SIZE) {
                return null;
            }
            updated.set(ModDataComponents.COMPARISON_LIST.get(), comparisons);
            return updated;
        }
        return null;
    }
}
