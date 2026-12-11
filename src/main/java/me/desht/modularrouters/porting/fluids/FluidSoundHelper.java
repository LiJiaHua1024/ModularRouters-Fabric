package me.desht.modularrouters.porting.fluids;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public final class FluidSoundHelper {
    private FluidSoundHelper() {
    }

    public static SoundEvent bucketEmpty(Fluid fluid) {
        return fluid == Fluids.LAVA || fluid == Fluids.FLOWING_LAVA ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
    }

    public static SoundEvent bucketFill(Fluid fluid) {
        return fluid == Fluids.LAVA || fluid == Fluids.FLOWING_LAVA ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL;
    }

    public static SoundEvent vaporize(Fluid fluid) {
        return SoundEvents.FIRE_EXTINGUISH;
    }
}
