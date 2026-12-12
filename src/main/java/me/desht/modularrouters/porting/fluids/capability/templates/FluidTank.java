package me.desht.modularrouters.porting.fluids.capability.templates;

import me.desht.modularrouters.porting.fluids.FluidStack;
import me.desht.modularrouters.porting.fluids.capability.IFluidHandler;

import java.util.function.Predicate;

public class FluidTank implements IFluidHandler {
    protected final int capacity;
    protected final Predicate<FluidStack> validator;
    protected FluidStack fluid = FluidStack.EMPTY.copy();

    public FluidTank(int capacity) {
        this(capacity, stack -> true);
    }

    public FluidTank(int capacity, Predicate<FluidStack> validator) {
        this.capacity = capacity;
        this.validator = validator;
    }

    public void setFluid(FluidStack fluid) {
        this.fluid = fluid == null ? FluidStack.EMPTY.copy() : fluid.copy();
        onContentsChanged();
    }

    public FluidStack getFluid() {
        return fluid;
    }

    public int getFluidAmount() {
        return fluid.getAmount();
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isEmpty() {
        return fluid.isEmpty();
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        validateTank(tank);
        return fluid;
    }

    @Override
    public int getTankCapacity(int tank) {
        validateTank(tank);
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        validateTank(tank);
        return validator.test(stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty() || !isFluidValid(0, resource)) return 0;
        if (!fluid.isEmpty() && !fluid.isFluidEqual(resource)) return 0;
        int filled = Math.min(capacity - fluid.getAmount(), resource.getAmount());
        if (filled > 0 && action.execute()) {
            if (fluid.isEmpty()) fluid = resource.copyWithAmount(filled);
            else fluid.grow(filled);
            onContentsChanged();
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty() || fluid.isEmpty() || !fluid.isFluidEqual(resource)) {
            return FluidStack.EMPTY.copy();
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0 || fluid.isEmpty()) return FluidStack.EMPTY.copy();
        int drained = Math.min(maxDrain, fluid.getAmount());
        FluidStack result = fluid.copyWithAmount(drained);
        if (drained > 0 && action.execute()) {
            fluid.shrink(drained);
            if (fluid.getAmount() <= 0) fluid = FluidStack.EMPTY.copy();
            onContentsChanged();
        }
        return result;
    }

    protected void onContentsChanged() {
    }

    private void validateTank(int tank) {
        if (tank != 0) throw new IndexOutOfBoundsException("Tank " + tank);
    }
}
