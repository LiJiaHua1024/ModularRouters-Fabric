package me.desht.modularrouters.porting.fluids.capability;

import me.desht.modularrouters.porting.fluids.FluidStack;

public interface IFluidHandler {
    enum FluidAction {
        EXECUTE(true), SIMULATE(false);

        private final boolean execute;

        FluidAction(boolean execute) {
            this.execute = execute;
        }

        public boolean execute() {
            return execute;
        }

        public boolean simulate() {
            return !execute;
        }
    }

    int getTanks();

    FluidStack getFluidInTank(int tank);

    int getTankCapacity(int tank);

    boolean isFluidValid(int tank, FluidStack stack);

    int fill(FluidStack resource, FluidAction action);

    FluidStack drain(FluidStack resource, FluidAction action);

    FluidStack drain(int maxDrain, FluidAction action);
}
