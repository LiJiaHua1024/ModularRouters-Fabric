package me.desht.modularrouters.porting.fluids;

import me.desht.modularrouters.ModularRouters;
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

    public static me.desht.modularrouters.porting.capabilities.LazyOptional<me.desht.modularrouters.porting.fluids.capability.IFluidHandlerItem> getFluidHandler(ItemStack stack) {
        return me.desht.modularrouters.porting.capabilities.LazyOptional.ofNullable(
                me.desht.modularrouters.porting.capabilities.Capabilities.findItem(stack, me.desht.modularrouters.porting.capabilities.Capabilities.FluidHandler.ITEM));
    }

    public static me.desht.modularrouters.porting.capabilities.LazyOptional<IFluidHandler> getFluidHandler(
            net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, @javax.annotation.Nullable net.minecraft.core.Direction side) {
        return me.desht.modularrouters.porting.capabilities.LazyOptional.ofNullable(
                me.desht.modularrouters.porting.capabilities.Capabilities.FluidHandler.BLOCK.find(level, pos, side));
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
        return fluid.getBucket() == Items.AIR ? ItemStack.EMPTY : new ItemStack(fluid.getBucket());
    }

    public static FluidStack tryFluidTransfer(IFluidHandler fluidDestination, IFluidHandler fluidSource, int maxDrain, boolean doTransfer) {
        FluidStack drainable = fluidSource.drain(maxDrain, IFluidHandler.FluidAction.SIMULATE);
        return tryFluidTransfer(fluidDestination, fluidSource, drainable, doTransfer);
    }

    public static FluidStack tryFluidTransfer(IFluidHandler fluidDestination, IFluidHandler fluidSource, FluidStack drainable, boolean doTransfer) {
        if (drainable == null || drainable.isEmpty()) return FluidStack.EMPTY.copy();
        int fillable = fluidDestination.fill(drainable, IFluidHandler.FluidAction.SIMULATE);
        if (fillable <= 0) return FluidStack.EMPTY.copy();

        FluidStack exact = fluidSource.drain(drainable.copyWithAmount(fillable), IFluidHandler.FluidAction.SIMULATE);
        if (exact.isEmpty() || exact.getAmount() != fillable || !exact.isFluidEqual(drainable)) {
            return FluidStack.EMPTY.copy();
        }
        if (!doTransfer) {
            return exact;
        }

        FluidStack drained = fluidSource.drain(exact, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty() || drained.getAmount() != exact.getAmount() || !drained.isFluidEqual(exact)) {
            rollbackSource(fluidSource, drained);
            return FluidStack.EMPTY.copy();
        }

        int filled = fluidDestination.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        if (filled == drained.getAmount()) {
            return drained.copy();
        }

        // The destination accepted a different amount in execution than it promised in simulation.
        // Try to make the operation atomic: reclaim any partial fill and return all fluid to the source.
        if (filled > 0) {
            FluidStack reclaimTemplate = drained.copyWithAmount(filled);
            FluidStack reclaimed = fluidDestination.drain(reclaimTemplate, IFluidHandler.FluidAction.EXECUTE);
            if (!reclaimed.isEmpty()) {
                rollbackSource(fluidSource, reclaimed);
            }
        }
        int unfilled = drained.getAmount() - filled;
        if (unfilled > 0) {
            rollbackSource(fluidSource, drained.copyWithAmount(unfilled));
        }
        ModularRouters.LOGGER.warn("fluid transfer simulation/execution mismatch: filled {}/{} mB; transfer rolled back where possible", filled, drained.getAmount());
        return FluidStack.EMPTY.copy();
    }

    private static void rollbackSource(IFluidHandler fluidSource, FluidStack fluid) {
        if (fluid == null || fluid.isEmpty()) {
            return;
        }
        int restored = fluidSource.fill(fluid, IFluidHandler.FluidAction.EXECUTE);
        if (restored != fluid.getAmount()) {
            ModularRouters.LOGGER.error("failed to fully restore {}/{} mB during fluid transfer rollback", restored, fluid.getAmount());
        }
    }
}
