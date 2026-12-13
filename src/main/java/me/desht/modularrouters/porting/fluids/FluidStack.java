package me.desht.modularrouters.porting.fluids;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;
import java.util.Objects;

public class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    private final Fluid fluid;
    @Nullable
    private CompoundTag tag;
    private int amount;

    public FluidStack(Fluid fluid, int amount) {
        this(fluid, amount, null);
    }

    public FluidStack(Fluid fluid, int amount, @Nullable CompoundTag nbt) {
        this.fluid = fluid == null ? Fluids.EMPTY : fluid;
        this.amount = Math.max(0, amount);
        this.tag = nbt == null ? null : nbt.copy();
    }

    public FluidStack(FluidStack stack, int amount) {
        this(stack.getFluid(), amount, stack.getTag());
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

    public boolean hasTag() {
        return tag != null;
    }

    @Nullable
    public CompoundTag getTag() {
        return tag;
    }

    public void setTag(@Nullable CompoundTag tag) {
        this.tag = tag;
    }

    public CompoundTag getOrCreateTag() {
        if (tag == null) {
            tag = new CompoundTag();
        }
        return tag;
    }

    public FluidStack copy() {
        return new FluidStack(fluid, amount, tag);
    }

    public FluidStack copyWithAmount(int amount) {
        return new FluidStack(fluid, amount, tag);
    }

    public boolean isFluidEqual(FluidStack other) {
        return other != null && fluid == other.fluid && Objects.equals(tag, other.tag);
    }

    public Component getDisplayName() {
        return FluidDisplayNames.getName(fluid);
    }

    public Component getHoverName() {
        return FluidDisplayNames.getName(fluid);
    }

    public CompoundTag writeToNBT(CompoundTag nbt) {
        nbt.putString("FluidName", BuiltInRegistries.FLUID.getKey(fluid).toString());
        nbt.putInt("Amount", amount);
        if (tag != null) {
            nbt.put("Tag", tag.copy());
        }
        return nbt;
    }

    public static FluidStack loadFluidStackFromNBT(CompoundTag nbt) {
        if (nbt == null || !nbt.contains("FluidName")) {
            return EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(nbt.getString("FluidName"));
        if (id == null) return EMPTY;
        Fluid fluid = BuiltInRegistries.FLUID.get(id);
        if (fluid == Fluids.EMPTY) return EMPTY;
        int amount = nbt.getInt("Amount");
        CompoundTag tag = nbt.contains("Tag") ? nbt.getCompound("Tag") : null;
        return new FluidStack(fluid, amount, tag);
    }

    public void writeToPacket(FriendlyByteBuf buf) {
        if (isEmpty()) {
            buf.writeBoolean(false);
        } else {
            buf.writeBoolean(true);
            buf.writeId(BuiltInRegistries.FLUID, fluid);
            buf.writeVarInt(amount);
            buf.writeNbt(tag);
        }
    }

    public static FluidStack readFromPacket(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) {
            return EMPTY;
        }
        Fluid fluid = buf.readById(BuiltInRegistries.FLUID);
        int amount = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        return fluid == null || fluid == Fluids.EMPTY ? EMPTY : new FluidStack(fluid, amount, tag);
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
        return Objects.hash(fluid, tag, amount);
    }
}
