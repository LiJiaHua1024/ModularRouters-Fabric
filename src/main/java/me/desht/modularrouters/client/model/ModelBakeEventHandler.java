package me.desht.modularrouters.client.model;

import me.desht.modularrouters.core.ModBlocks;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

public class ModelBakeEventHandler {
    private ModelBakeEventHandler() {}

    public static void register() {
        ModelLoadingPlugin.register(ctx -> {
            Set<ModelResourceLocation> routerModels = collectModelIds(ModBlocks.MODULAR_ROUTER.get());
            Set<ModelResourceLocation> frameModels = collectModelIds(ModBlocks.TEMPLATE_FRAME.get());
            ctx.modifyModelAfterBake().register((model, context) -> {
                if (model == null) return null;
                if (context.id() instanceof ModelResourceLocation mrl) {
                    if (routerModels.contains(mrl)) {
                        return new CamouflagingModel.RouterModel(model);
                    }
                    if (frameModels.contains(mrl)) {
                        return new CamouflagingModel.TemplateFrameModel(model);
                    }
                }
                return model;
            });
        });
    }

    private static Set<ModelResourceLocation> collectModelIds(Block block) {
        Set<ModelResourceLocation> ids = new HashSet<>();
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            ids.add(BlockModelShaper.stateToModelLocation(state));
        }
        return ids;
    }
}
