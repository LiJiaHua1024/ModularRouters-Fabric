package me.desht.modularrouters.porting.fluids;

import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluid;

public final class FluidDisplayNames {
    private FluidDisplayNames() {
    }

    public static Component getName(Fluid fluid) {
        return Component.translatable(Util.makeDescriptionId("fluid", BuiltInRegistries.FLUID.getKey(fluid)));
    }
}
