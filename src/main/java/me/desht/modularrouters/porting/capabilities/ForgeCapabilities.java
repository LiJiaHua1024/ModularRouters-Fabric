package me.desht.modularrouters.porting.capabilities;

import me.desht.modularrouters.porting.energy.IEnergyStorage;
import me.desht.modularrouters.porting.fluids.capability.IFluidHandler;
import me.desht.modularrouters.porting.fluids.capability.IFluidHandlerItem;
import me.desht.modularrouters.porting.items.IItemHandler;
import net.minecraft.core.Direction;

public final class ForgeCapabilities {
    public static final BlockCapability<IItemHandler, Direction> ITEM_HANDLER = Capabilities.ItemHandler.BLOCK;
    public static final BlockCapability<IFluidHandler, Direction> FLUID_HANDLER = Capabilities.FluidHandler.BLOCK;
    public static final ItemCapability<IFluidHandlerItem, Void> FLUID_HANDLER_ITEM = Capabilities.FluidHandler.ITEM;
    public static final BlockCapability<IEnergyStorage, Direction> ENERGY = Capabilities.EnergyStorage.BLOCK;
}
