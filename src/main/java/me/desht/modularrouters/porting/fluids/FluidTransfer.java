package me.desht.modularrouters.porting.fluids;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;

public final class FluidTransfer {
    private FluidTransfer() {
    }

    /** Fabric Transfer API droplets per millibucket (81000 droplets / 1000 mB). */
    public static final long DROPLETS_PER_MB = 81L;

    public static long mbToDroplets(int mb) {
        return mb * DROPLETS_PER_MB;
    }

    public static int dropletsToMb(long droplets) {
        return (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS_PER_MB);
    }

    public static FluidVariant toVariant(FluidStack stack) {
        return stack == null || stack.isEmpty() ? FluidVariant.blank() : FluidVariant.of(stack.getFluid(), stack.getComponents());
    }

    public static FluidStack fromVariant(FluidVariant variant, long droplets) {
        return variant == null || variant.isBlank() || droplets <= 0 ?
                FluidStack.EMPTY.copy() :
                new FluidStack(variant.getFluid(), dropletsToMb(droplets), variant.getComponents());
    }
}
