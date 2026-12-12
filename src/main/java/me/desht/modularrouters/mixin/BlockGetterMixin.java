package me.desht.modularrouters.mixin;

import me.desht.modularrouters.block.CamouflageableBlock;
import me.desht.modularrouters.block.tile.ICamouflageable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockGetter.class)
public interface BlockGetterMixin extends BlockGetter {
    @Inject(method = "getLightEmission", at = @At("HEAD"), cancellable = true)
    default void modularrouters$positionalLightEmission(BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (getBlockState(pos).getBlock() instanceof CamouflageableBlock block) {
            ICamouflageable camo = block.getCamoState(this, pos);
            if (camo != null && camo.extendedMimic() && !block.isBlacklisted(camo.getCamouflage())) {
                cir.setReturnValue(camo.getCamouflage().getLightEmission());
            }
        }
    }
}
