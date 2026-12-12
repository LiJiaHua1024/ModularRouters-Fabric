package me.desht.modularrouters.client.model;

import me.desht.modularrouters.core.ModBlocks;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

public final class ModelBakeEventHandler {
    private ModelBakeEventHandler() {
    }

    public static void init() {
        ModelLoadingPlugin.register(context -> context.modifyModelAfterBake().register(ModelModifier.WRAP_PHASE, (model, bakeContext) -> {
            if (model == null || bakeContext.topLevelId() == null) return model;
            ModelResourceLocation id = bakeContext.topLevelId();
            if (matches(ModBlocks.MODULAR_ROUTER.get(), id)) {
                return new CamouflagingModel.RouterModel(model);
            }
            if (matches(ModBlocks.TEMPLATE_FRAME.get(), id)) {
                return new CamouflagingModel.TemplateFrameModel(model);
            }
            return model;
        }));
    }

    private static boolean matches(Block block, ModelResourceLocation id) {
        Set<ModelResourceLocation> ids = new HashSet<>();
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            ids.add(BlockModelShaper.stateToModelLocation(state));
        }
        return ids.contains(id);
    }
}
