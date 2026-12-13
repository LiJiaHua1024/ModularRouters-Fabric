package me.desht.modularrouters.client.model;

import me.desht.modularrouters.block.CamouflageableBlock;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

public abstract class CamouflagingModel extends ForwardingBakedModel {
    CamouflagingModel(BakedModel baseModel) {
        this.wrapped = baseModel;
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos,
                               Supplier<RandomSource> randomSupplier, RenderContext context) {
        BlockState camoState = camouflageAt(blockView, pos, state);
        if (camoState != null) {
            BakedModel camoModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(camoState);
            if (camoModel != null && !(camoModel instanceof CamouflagingModel)) {
                camoModel.emitBlockQuads(blockView, camoState, pos, randomSupplier, context);
                return;
            }
        }
        super.emitBlockQuads(blockView, state, pos, randomSupplier, context);
    }

    private static BlockState camouflageAt(BlockAndTintGetter blockView, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CamouflageableBlock)) return null;
        if (blockView.getBlockEntityRenderData(pos) instanceof BlockState camoState
                && !(camoState.getBlock() instanceof CamouflageableBlock)) {
            return camoState;
        }
        return null;
    }

    static class RouterModel extends CamouflagingModel {
        RouterModel(BakedModel baseModel) {
            super(baseModel);
        }
    }

    static class TemplateFrameModel extends CamouflagingModel {
        TemplateFrameModel(BakedModel baseModel) {
            super(baseModel);
        }
    }
}
