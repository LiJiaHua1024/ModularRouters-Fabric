package me.desht.modularrouters.client;

import me.desht.modularrouters.block.CamouflageableBlock;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.core.ModBlocks;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.porting.registries.RegistryObject;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;

public class ColorHandlers {
    public static void register() {
        for (RegistryObject<Item> item : ModItems.ITEMS.getEntries()) {
            if (item.get() instanceof ModItems.ITintable tintable) {
                ColorProviderRegistry.ITEM.register((stack, tintIndex) -> switch (tintIndex) {
                    case 0, 2 -> TintColor.WHITE.getRGB();
                    case 1 -> tintable.getItemTint().getRGB();
                    default -> TintColor.BLACK.getRGB();
                }, item.get());
            }
        }

        ColorProviderRegistry.BLOCK.register((state, reader, pos, tintIndex) -> {
            if (pos == null || reader == null) return -1;
            if (reader.getBlockEntityRenderData(pos) instanceof net.minecraft.world.level.block.state.BlockState camouflage
                    && !(camouflage.getBlock() instanceof CamouflageableBlock)) {
                return Minecraft.getInstance().getBlockColors().getColor(camouflage, reader, pos, tintIndex);
            } else {
                return 0xffffff;
            }
        }, ModBlocks.MODULAR_ROUTER.get(), ModBlocks.TEMPLATE_FRAME.get());
    }
}
