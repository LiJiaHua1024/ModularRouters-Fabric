package me.desht.modularrouters.porting.capabilities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class BlockCapabilityCache<T, C> {
    private final BlockCapability<T, C> capability;
    private final Level level;
    private final BlockPos pos;
    private final C context;

    private BlockCapabilityCache(BlockCapability<T, C> capability, Level level, BlockPos pos, C context) {
        this.capability = capability;
        this.level = level;
        this.pos = pos.immutable();
        this.context = context;
    }

    public static <T, C> BlockCapabilityCache<T, C> create(BlockCapability<T, C> capability, Level level, BlockPos pos, C context) {
        return new BlockCapabilityCache<>(capability, level, pos, context);
    }

    public T getCapability() {
        // Match NeoForge BlockCapabilityCache semantics: querying an unloaded target
        // must return no capability rather than generating/loading that chunk.
        if (!level.isLoaded(pos)) return null;
        return capability.find(level, pos, context);
    }
}
