package me.desht.modularrouters.porting.capabilities;

import me.desht.modularrouters.api.matching.MatcherProvider;
import me.desht.modularrouters.porting.energy.EnergyAdapters;
import me.desht.modularrouters.porting.energy.IEnergyStorage;
import me.desht.modularrouters.porting.fluids.capability.FluidStorageHandler;
import me.desht.modularrouters.porting.fluids.capability.IFluidHandlerItem;
import me.desht.modularrouters.porting.fluids.capability.ItemFluidStorageHandler;
import me.desht.modularrouters.porting.items.IItemHandler;
import me.desht.modularrouters.porting.items.ItemHandlerSlotStorage;
import me.desht.modularrouters.porting.items.ItemStorageHandler;
import me.desht.modularrouters.util.MiscUtil;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class Capabilities {
    private Capabilities() {
    }

    public static final class ItemHandler {
        private ItemHandler() {
        }

        public static final BlockCapability<IItemHandler, Direction> BLOCK = BlockCapability.create(
                MiscUtil.RL("item_handler"), IItemHandler.class, Direction.class,
                (level, pos, side) -> {
                    var storage = ItemStorage.SIDED.find(level, pos, side);
                    return storage == null ? null : new ItemStorageHandler(storage);
                });
    }

    public static final class FluidHandler {
        private FluidHandler() {
        }

        public static final BlockCapability<me.desht.modularrouters.porting.fluids.capability.IFluidHandler, Direction> BLOCK = BlockCapability.create(
                MiscUtil.RL("fluid_handler"), me.desht.modularrouters.porting.fluids.capability.IFluidHandler.class, Direction.class,
                (level, pos, side) -> {
                    var storage = FluidStorage.SIDED.find(level, pos, side);
                    return storage == null ? null : new FluidStorageHandler(storage);
                });

        public static final ItemCapability<IFluidHandlerItem, Void> ITEM = ItemCapability.createVoid(
                MiscUtil.RL("fluid_handler_item"), IFluidHandlerItem.class);
    }

    public static final class EnergyStorage {
        private EnergyStorage() {
        }

        public static final BlockCapability<IEnergyStorage, Direction> BLOCK = BlockCapability.create(
                MiscUtil.RL("energy_storage"), IEnergyStorage.class, Direction.class,
                (level, pos, side) -> {
                    var storage = team.reborn.energy.api.EnergyStorage.SIDED.find(level, pos, side);
                    return storage == null ? null : EnergyAdapters.fromFabric(storage);
                });

        public static final ItemCapability<IEnergyStorage, Void> ITEM = ItemCapability.createVoid(
                MiscUtil.RL("energy_storage_item"), IEnergyStorage.class);
    }

    @SuppressWarnings("unchecked")
    public static <T> T findItem(ItemStack stack, ItemCapability<T, Void> capability) {
        if (stack.isEmpty()) return null;
        if (capability == EnergyStorage.ITEM) {
            ContainerItemContext context = ContainerItemContext.withConstant(stack);
            var storage = context.find(team.reborn.energy.api.EnergyStorage.ITEM);
            return storage == null ? null : (T) EnergyAdapters.fromFabric(storage);
        }
        if (capability == FluidHandler.ITEM) {
            // Constant contexts are suitable for inspection; operational router buffers use findItemInHandler().
            ContainerItemContext context = ContainerItemContext.withConstant(stack);
            var storage = context.find(FluidStorage.ITEM);
            return storage == null ? null : (T) new me.desht.modularrouters.porting.fluids.capability.ConstantItemFluidStorageHandler(storage, stack);
        }
        if (capability.apiClass() == MatcherProvider.class && stack.getItem() instanceof MatcherProvider provider) {
            return (T) provider;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public static <T> T findItemInHandler(me.desht.modularrouters.porting.items.IItemHandler handler, int slot, ItemCapability<T, Void> capability) {
        ItemStack stack = handler.getStackInSlot(slot);
        if (stack.isEmpty()) return null;
        if (capability == FluidHandler.ITEM) {
            return (T) ItemFluidStorageHandler.find(handler, slot);
        }
        if (capability == EnergyStorage.ITEM) {
            ContainerItemContext context = ContainerItemContext.ofSingleSlot(new ItemHandlerSlotStorage(handler, slot));
            var storage = context.find(team.reborn.energy.api.EnergyStorage.ITEM);
            return storage == null ? null : (T) EnergyAdapters.fromFabric(storage);
        }
        return findItem(stack, capability);
    }

    public static <T, C> T findBlock(Level level, BlockCapability<T, C> capability, BlockPos pos, C context) {
        return capability.find(level, pos, context);
    }
}
