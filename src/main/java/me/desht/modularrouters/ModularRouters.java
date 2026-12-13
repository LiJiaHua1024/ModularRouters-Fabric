package me.desht.modularrouters;

import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.core.*;
import me.desht.modularrouters.event.TickEventHandler;
import me.desht.modularrouters.integration.IntegrationHandler;
import me.desht.modularrouters.integration.XPCollection;
import me.desht.modularrouters.logic.compiled.CompiledActivatorModule;
import me.desht.modularrouters.network.PacketHandler;
import me.desht.modularrouters.porting.common.ServerLifecycleHooks;
import me.desht.modularrouters.util.ModNameCache;
import me.desht.modularrouters.util.Scheduler;
import me.desht.modularrouters.util.WildcardedRLMatcher;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import team.reborn.energy.api.EnergyStorage;

public class ModularRouters implements ModInitializer {
    public static final String MODID = "modularrouters";
    public static final String MODNAME = "Modular Routers";

    public static final Logger LOGGER = LogManager.getLogger(MODNAME);

    private static WildcardedRLMatcher dimensionBlacklist;

    @Override
    public void onInitialize() {
        LOGGER.info(MODNAME + " (Unofficial Fabric 1.20.1) is loading!");

        ConfigHolder.init();

        ModBlocks.BLOCKS.register();
        ModItems.ITEMS.register();
        ModBlockEntities.BLOCK_ENTITIES.register();
        ModMenuTypes.MENUS.register();
        ModSounds.SOUNDS.register();
        ModRecipes.RECIPES.register();
        ModCreativeModeTabs.TABS.register();

        PacketHandler.setupNetwork();
        IntegrationHandler.registerAll();
        ModNameCache.init();

        registerTransferApis();
        registerLifecycleEvents();
    }

    private void registerTransferApis() {
        ItemStorage.SIDED.registerForBlockEntity(
                (router, side) -> router.getFabricItemStorage(side),
                ModBlockEntities.MODULAR_ROUTER.get()
        );
        FluidStorage.SIDED.registerForBlockEntity(
                (router, side) -> router.getFabricFluidStorage(side),
                ModBlockEntities.MODULAR_ROUTER.get()
        );
        EnergyStorage.SIDED.registerForBlockEntity(
                (router, side) -> router.getFabricEnergyStorage(side),
                ModBlockEntities.MODULAR_ROUTER.get()
        );
    }

    private void registerLifecycleEvents() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            ServerLifecycleHooks.setCurrentServer(server);
            XPCollection.detectXPTypes();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ServerLifecycleHooks.setCurrentServer(null);
            CompiledActivatorModule.clearInteractionBlacklist();
            Scheduler.server().clear();
            TickEventHandler.TickCounter = 0;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            TickEventHandler.onServerTickEnd();
            Scheduler.server().onTick();
        });
    }

    public static WildcardedRLMatcher getDimensionBlacklist() {
        if (dimensionBlacklist == null) {
            dimensionBlacklist = new WildcardedRLMatcher(ConfigHolder.common.module.dimensionBlacklist.get());
        }
        return dimensionBlacklist;
    }

    public static void clearDimensionBlacklist() {
        dimensionBlacklist = null;
    }
}
