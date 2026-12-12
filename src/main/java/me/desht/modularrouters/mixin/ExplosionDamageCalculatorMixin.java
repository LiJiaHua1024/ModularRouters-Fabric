package me.desht.modularrouters.mixin;

import me.desht.modularrouters.block.ModularRouterBlock;
import me.desht.modularrouters.core.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(ExplosionDamageCalculator.class)
public abstract class ExplosionDamageCalculatorMixin {
    @Inject(method = "getBlockExplosionResistance", at = @At("HEAD"), cancellable = true)
    private void modularrouters$routerBlastResistance(Explosion explosion, BlockGetter level, BlockPos pos,
                                                       BlockState state, FluidState fluid,
                                                       CallbackInfoReturnable<Optional<Float>> cir) {
        if (state.is(ModBlocks.MODULAR_ROUTER.get()) && state.getBlock() instanceof ModularRouterBlock routerBlock) {
            cir.setReturnValue(Optional.of(routerBlock.getRouterExplosionResistance(level, pos)));
        }
    }

    @Inject(method = "shouldBlockExplode", at = @At("HEAD"), cancellable = true)
    private void modularrouters$routerBlastProtection(Explosion explosion, BlockGetter level, BlockPos pos,
                                                       BlockState state, float power,
                                                       org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (state.is(ModBlocks.MODULAR_ROUTER.get()) && state.getBlock() instanceof ModularRouterBlock routerBlock
                && !routerBlock.canRouterBeDestroyedByEntity(level, pos)) {
            cir.setReturnValue(false);
        }
    }
}
