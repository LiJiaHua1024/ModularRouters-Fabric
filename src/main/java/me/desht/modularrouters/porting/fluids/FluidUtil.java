package me.desht.modularrouters.porting.fluids;

import me.desht.modularrouters.porting.fluids.capability.IFluidHandler;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.Optional;

public final class FluidUtil {
    private FluidUtil() {
    }

    public static Optional<FluidStack> getFluidContained(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        if (stack.is(Items.WATER_BUCKET)) return Optional.of(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME));
        if (stack.is(Items.LAVA_BUCKET)) return Optional.of(new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME));

        ContainerItemContext context = ContainerItemContext.withConstant(stack);
        Storage<FluidVariant> storage = context.find(FluidStorage.ITEM);
        if (storage != null) {
            for (StorageView<FluidVariant> view : storage.nonEmptyViews()) {
                if (!view.isResourceBlank() && view.getAmount() > 0) {
                    return Optional.of(FluidTransfer.fromVariant(view.getResource(), view.getAmount()));
                }
            }
        }
        return Optional.empty();
    }

    public static ItemStack getFilledBucket(FluidStack fluidStack) {
        if (fluidStack == null || fluidStack.isEmpty()) return ItemStack.EMPTY;
        Fluid fluid = fluidStack.getFluid();
        if (fluid == Fluids.WATER) return new ItemStack(Items.WATER_BUCKET);
        if (fluid == Fluids.LAVA) return new ItemStack(Items.LAVA_BUCKET);
        return ItemStack.EMPTY;
    }

    public static FluidStack tryFluidTransfer(IFluidHandler fluidDestination, IFluidHandler fluidSource, int maxDrain, boolean doTransfer) {
        FluidStack drainable = fluidSource.drain(maxDrain, IFluidHandler.FluidAction.SIMULATE);
        return tryFluidTransfer(fluidDestination, fluidSource, drainable, doTransfer);
    }

    public static FluidStack tryFluidTransfer(IFluidHandler fluidDestination, IFluidHandler fluidSource, FluidStack drainable, boolean doTransfer) {
        if (drainable == null || drainable.isEmpty()) return FluidStack.EMPTY.copy();
        int fillable = fluidDestination.fill(drainable, IFluidHandler.FluidAction.SIMULATE);
        if (fillable <= 0) return FluidStack.EMPTY.copy();
        FluidStack transferred = drainable.copyWithAmount(fillable);
        if (doTransfer) {
            int filled = fluidDestination.fill(transferred, IFluidHandler.FluidAction.EXECUTE);
            if (filled <= 0) {
                return FluidStack.EMPTY.copy();
            }
            FluidStack actuallyTransferred = transferred.copyWithAmount(filled);
            fluidSource.drain(actuallyTransferred, IFluidHandler.FluidAction.EXECUTE);
            return actuallyTransferred;
        }
        return transferred;
    }
}
