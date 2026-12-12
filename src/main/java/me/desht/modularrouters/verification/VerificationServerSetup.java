package me.desht.modularrouters.verification;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.block.ModularRouterBlock;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.core.ModBlockEntities;
import me.desht.modularrouters.core.ModBlocks;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.util.Scheduler;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Deterministic local-server fixture used only by the automated release verification. */
public final class VerificationServerSetup {
    public static final String PROPERTY = "modularrouters.verify.server";
    public static final BlockPos ROUTER_POS = new BlockPos(0, 101, 0);
    public static final BlockPos CHEST_POS = new BlockPos(0, 101, -1);

    private VerificationServerSetup() {
    }

    public static boolean enabled() {
        return Boolean.getBoolean(PROPERTY);
    }

    public static void register() {
        if (!enabled()) return;

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerLevel level = server.overworld();
            for (int x = -3; x <= 3; x++) {
                for (int z = -3; z <= 3; z++) {
                    level.setBlockAndUpdate(new BlockPos(x, 100, z), Blocks.STONE.defaultBlockState());
                }
            }
            level.setBlockAndUpdate(ROUTER_POS, ModBlocks.MODULAR_ROUTER.get().defaultBlockState()
                    .setValue(ModularRouterBlock.FACING, Direction.NORTH));
            level.setBlockAndUpdate(CHEST_POS, Blocks.CHEST.defaultBlockState());
            level.getBlockEntity(ROUTER_POS, ModBlockEntities.MODULAR_ROUTER.get()).ifPresent(router -> {
                router.getModules().setStackInSlot(0, ModItems.SENDER_MODULE_1.toStack());
                router.getModules().setStackInSlot(1, ModItems.FLUID_MODULE.toStack());
                router.getModules().setStackInSlot(2, ModItems.ENERGY_DISTRIBUTOR_MODULE.toStack());
                me.desht.modularrouters.porting.items.ItemHandlerHelper.insertItem(router.getUpgrades(), ModItems.SPEED_UPGRADE.toStack(), false);
                router.insertBuffer(new ItemStack(net.minecraft.world.item.Items.APPLE, 16));
            });
            ModularRouters.LOGGER.info("[MR_VERIFY] server fixture ready at {}", ROUTER_POS);
        });

        ServerLoginConnectionEvents.INIT.register((handler, server) ->
                ModularRouters.LOGGER.info("[MR_VERIFY] server login init"));
        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) ->
                ModularRouters.LOGGER.info("[MR_VERIFY] server configuration"));
        ServerPlayConnectionEvents.INIT.register((handler, server) ->
                ModularRouters.LOGGER.info("[MR_VERIFY] server play init"));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerLevel level = server.overworld();
            Scheduler.server().schedule(() -> {
                handler.player.teleportTo(level, 0.5, 101.0, 2.5, 180.0f, 0.0f);
                handler.player.getInventory().setItem(0, ModItems.SENDER_MODULE_1.toStack());
                handler.player.getInventory().setItem(1, ModItems.FLUID_MODULE.toStack());
                handler.player.getInventory().setItem(2, ModItems.ENERGY_DISTRIBUTOR_MODULE.toStack());
                handler.player.getInventory().selected = 0;
                ModularRouters.LOGGER.info("[MR_VERIFY] joined client positioned and equipped");
            }, 20);
        });
    }
}
