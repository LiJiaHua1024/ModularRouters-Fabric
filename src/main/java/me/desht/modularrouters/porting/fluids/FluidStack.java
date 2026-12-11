package me.desht.modularrouters.porting.fluids;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import me.desht.modularrouters.porting.fluids.FluidDisplayNames;

import java.util.Objects;

public class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    private final Fluid fluid;
    private final DataComponentPatch components;
    private int amount;

    public FluidStack(Fluid fluid, int amount) {
        this(fluid, amount, DataComponentPatch.EMPTY);
    }

    public FluidStack(Fluid fluid, int amount, DataComponentPatch components) {
        this.fluid = fluid == null ? Fluids.EMPTY : fluid;
        this.amount = Math.max(0, amount);
        this.components = components == null ? DataComponentPatch.EMPTY : components;
    }

    public boolean isEmpty() {
        return fluid == Fluids.EMPTY || amount <= 0;
    }

    public Fluid getFluid() {
        return fluid;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = Math.max(0, amount);
    }

    public void grow(int amount) {
        setAmount(this.amount + amount);
    }

    public void shrink(int amount) {
        setAmount(this.amount - amount);
    }

    public DataComponentPatch getComponents() {
        return components;
    }

    public FluidStack copy() {
        return new FluidStack(fluid, amount, components);
    }

    public FluidStack copyWithAmount(int amount) {
        return new FluidStack(fluid, amount, components);
    }

    public boolean isFluidEqual(FluidStack other) {
        return other != null && fluid == other.fluid && components.equals(other.components);
    }

    public Component getHoverName() {
        return FluidDisplayNames.getName(fluid);
    }

    @Override
    public String toString() {
        return amount + " mB " + fluid;
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof FluidStack other)) return false;
        return amount == other.amount && isFluidEqual(other);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fluid, components, amount);
    }
}
