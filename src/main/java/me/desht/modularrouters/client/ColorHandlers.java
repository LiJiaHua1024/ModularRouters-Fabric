package me.desht.modularrouters.client;

import me.desht.modularrouters.block.tile.ICamouflageable;
import me.desht.modularrouters.client.util.TintColor;
import me.desht.modularrouters.core.ModBlocks;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.porting.registries.RegistryObject;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;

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
            BlockEntity te = reader.getBlockEntity(pos);
            if (te instanceof ICamouflageable camouflageable && camouflageable.getCamouflage() != null) {
                return Minecraft.getInstance().getBlockColors().getColor(camouflageable.getCamouflage(), te.getLevel(), pos, tintIndex);
            } else {
                return 0xffffff;
            }
        }, ModBlocks.MODULAR_ROUTER.get(), ModBlocks.TEMPLATE_FRAME.get());
    }
}
