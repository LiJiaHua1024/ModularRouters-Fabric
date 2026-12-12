package me.desht.modularrouters.client.model;

import me.desht.modularrouters.block.CamouflageableBlock;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

public abstract class CamouflagingModel implements BakedModel, FabricBakedModel {
    private final BakedModel baseModel;

    CamouflagingModel(BakedModel baseModel) {
        this.baseModel = baseModel;
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {
        BlockState camoState = camouflageAt(blockView, pos, state);
        BlockState renderState = camoState == null ? state : camoState;
        BakedModel model = camoState == null ? baseModel : Minecraft.getInstance().getBlockRenderer().getBlockModel(renderState);
        if (camoState == null) {
            ((FabricBakedModel) model).emitBlockQuads(blockView, renderState, pos, randomSupplier, context);
        } else {
            // Vanilla/Indigo normally resolves BlendMode.DEFAULT from the block being rendered,
            // which is still the router. Camouflaged quads must use the camouflage state's own
            // chunk render layer, otherwise cutout/translucent camouflage (e.g. glass) renders opaque.
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer == null) {
                ((FabricBakedModel) model).emitBlockQuads(blockView, renderState, pos, randomSupplier, context);
                return;
            }
            BlendMode camouflageBlendMode = BlendMode.fromRenderLayer(ItemBlockRenderTypes.getChunkRenderType(renderState));
            context.pushTransform(quad -> {
                if (quad.material().blendMode() == BlendMode.DEFAULT) {
                    quad.material(renderer.materialFinder()
                            .copyFrom(quad.material())
                            .blendMode(camouflageBlendMode)
                            .find());
                }
                return true;
            });
            try {
                ((FabricBakedModel) model).emitBlockQuads(blockView, renderState, pos, randomSupplier, context);
            } finally {
                context.popTransform();
            }
        }
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {
        ((FabricBakedModel) baseModel).emitItemQuads(stack, randomSupplier, context);
    }

    private static BlockState camouflageAt(BlockAndTintGetter blockView, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CamouflageableBlock)) return null;
        if (blockView.getBlockEntityRenderData(pos) instanceof BlockState camo) {
            return camo.getBlock() instanceof CamouflageableBlock ? null : camo;
        }
        return null;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
        return baseModel.getQuads(state, side, random);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return baseModel.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return baseModel.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return baseModel.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return baseModel.isCustomRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return baseModel.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return baseModel.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return baseModel.getOverrides();
    }

    static class RouterModel extends CamouflagingModel {
        public RouterModel(BakedModel baseModel) {
            super(baseModel);
        }
    }

    static class TemplateFrameModel extends CamouflagingModel {
        public TemplateFrameModel(BakedModel baseModel) {
            super(baseModel);
        }
    }
}
