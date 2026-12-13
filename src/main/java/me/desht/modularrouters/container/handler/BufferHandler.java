package me.desht.modularrouters.container.handler;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.core.ModBlocks;
import me.desht.modularrouters.porting.capabilities.Capabilities;
import me.desht.modularrouters.porting.capabilities.LazyOptional;
import me.desht.modularrouters.porting.energy.IEnergyStorage;
import me.desht.modularrouters.porting.fluids.FluidStack;
import me.desht.modularrouters.porting.fluids.capability.IFluidHandler;
import me.desht.modularrouters.porting.fluids.capability.IFluidHandlerItem;
import me.desht.modularrouters.porting.items.ItemStackHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

public class BufferHandler extends ItemStackHandler {
    private final ModularRouterBlockEntity router;
    private boolean hasFluidCap;
    private boolean hasEnergyCap;
    private long contentsVersion = 0;

    public long getContentsVersion() {
        return contentsVersion;
    }

    private final IFluidHandler adapter = new FluidItemAdapter(0);
    private final LazyOptional<IFluidHandler> fluidAdapter = LazyOptional.of(() -> adapter);

    public BufferHandler(ModularRouterBlockEntity router) {
        super(router.getBufferSlotCount());
        this.router = router;
        this.hasFluidCap = hasFluidCap(getStackInSlot(0));
        this.hasEnergyCap = hasEnergyCap(getStackInSlot(0));
    }

    @Override
    public void onContentsChanged(int slot) {
        contentsVersion++;
        ItemStack stack = getStackInSlot(slot);

        boolean newFluidCap = hasFluidCap(stack);
        boolean newEnergyCap = hasEnergyCap(stack);

        if (newFluidCap != hasFluidCap || newEnergyCap != hasEnergyCap) {
            if (router.getLevel() != null) {
                router.nonNullLevel().updateNeighborsAt(router.getBlockPos(), ModBlocks.MODULAR_ROUTER.get());
            }
        }
        hasFluidCap = newFluidCap;
        hasEnergyCap = newEnergyCap;

        router.setChanged();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        super.deserializeNBT(nbt);

        ItemStack stack = getStackInSlot(0);
        this.hasFluidCap = hasFluidCap(stack);
        this.hasEnergyCap = hasEnergyCap(stack);
    }

    public LazyOptional<IFluidHandlerItem> getFluidItemCapability() {
        ItemStack stack = getStackInSlot(0);
        return stack.getCount() == 1
                ? LazyOptional.ofNullable(Capabilities.findItemInHandler(this, 0, Capabilities.FluidHandler.ITEM))
                : LazyOptional.empty();
    }

    public LazyOptional<IFluidHandler> getFluidCapability() {
        return hasFluidCap ? fluidAdapter : LazyOptional.empty();
    }

    public LazyOptional<IEnergyStorage> getEnergyCapability() {
        ItemStack stack = getStackInSlot(0);
        return stack.getCount() == 1
                ? LazyOptional.ofNullable(Capabilities.findItemInHandler(this, 0, Capabilities.EnergyStorage.ITEM))
                : LazyOptional.empty();
    }

    private boolean hasFluidCap(ItemStack stack) {
        return stack.getCount() == 1 && Capabilities.findItem(stack, Capabilities.FluidHandler.ITEM) != null;
    }

    private boolean hasEnergyCap(ItemStack stack) {
        return stack.getCount() == 1 && Capabilities.findItem(stack, Capabilities.EnergyStorage.ITEM) != null;
    }

    public void invalidateCaps() {
        // no-op on Fabric
    }

    private class FluidItemAdapter implements IFluidHandler {
        private final int slot;

        FluidItemAdapter(int slot) {
            this.slot = slot;
        }

        @Override
        public int getTanks() {
            return getFluidItemCapability().map(IFluidHandler::getTanks).orElse(0);
        }

        @Nonnull
        @Override
        public FluidStack getFluidInTank(int tank) {
            return getFluidItemCapability().map(h -> h.getFluidInTank(tank)).orElse(FluidStack.EMPTY);
        }

        @Override
        public int getTankCapacity(int tank) {
            return getFluidItemCapability().map(h -> h.getTankCapacity(tank)).orElse(0);
        }

        @Override
        public boolean isFluidValid(int tank, @Nonnull FluidStack stack) {
            return getFluidItemCapability().map(h -> h.isFluidValid(tank, stack)).orElse(false);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return getFluidItemCapability().map(h -> {
                int filled = h.fill(resource, action);
                if (action.execute() && filled != 0) setStackInSlot(slot, h.getContainer());
                return filled;
            }).orElse(0);
        }

        @Nonnull
        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return getFluidItemCapability().map(h -> {
                FluidStack drained = h.drain(resource, action);
                if (action.execute() && !drained.isEmpty()) setStackInSlot(slot, h.getContainer());
                return drained;
            }).orElse(FluidStack.EMPTY);
        }

        @Nonnull
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return getFluidItemCapability().map(h -> {
                FluidStack drained = h.drain(maxDrain, action);
                if (action.execute() && !drained.isEmpty()) setStackInSlot(slot, h.getContainer());
                return drained;
            }).orElse(FluidStack.EMPTY);
        }
    }
}
