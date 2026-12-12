package me.desht.modularrouters;

import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.core.*;
import me.desht.modularrouters.integration.XPCollection;
import me.desht.modularrouters.network.NetworkHandler;
import me.desht.modularrouters.util.ModNameCache;
import me.desht.modularrouters.util.WildcardedRLMatcher;
import me.desht.modularrouters.util.transfer.RouterFluidStorage;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ModularRouters implements ModInitializer {
    public static final String MODID = "modularrouters";
    public static final String MODNAME = "Modular Routers";

    public static final Logger LOGGER = LogManager.getLogger(MODNAME);

    private static WildcardedRLMatcher dimensionBlacklist;
    private static net.minecraft.server.MinecraftServer currentServer;

    @Override
    public void onInitialize() {
        ConfigHolder.init();

        ModDataComponents.COMPONENTS.register();
        ModBlocks.BLOCKS.register();
        ModItems.ITEMS.register();
        ModBlockEntities.BLOCK_ENTITIES.register();
        ModMenuTypes.MENUS.register();
        ModSounds.SOUNDS.register();
        ModRecipes.RECIPES.register();
        ModCreativeModeTabs.TABS.register();

        NetworkHandler.register();
        registerCapabilities();

        ServerTickEvents.END_SERVER_TICK.register(server ->
                me.desht.modularrouters.util.Scheduler.server().tick());
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.dimension() == net.minecraft.world.level.Level.OVERWORLD) {
                me.desht.modularrouters.event.TickEventHandler.TickCounter++;
            }
        });
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            currentServer = server;
            XPCollection.detectXPTypes();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            currentServer = null;
            me.desht.modularrouters.logic.compiled.CompiledActivatorModule.clearInteractionBlacklist();
            me.desht.modularrouters.util.Scheduler.server().clear();
            me.desht.modularrouters.event.TickEventHandler.TickCounter = 0;
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                me.desht.modularrouters.porting.common.NeoForge.EVENT_BUS.post(
                        new me.desht.modularrouters.porting.event.PlayerEvent.PlayerLoggedInEvent(handler.player)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                me.desht.modularrouters.porting.common.NeoForge.EVENT_BUS.post(
                        new me.desht.modularrouters.porting.event.PlayerEvent.PlayerLoggedOutEvent(handler.player)));

        ModNameCache.init();
        LOGGER.info(MODNAME + " (Unofficial Fabric) is loading!");
    }

    private static void registerCapabilities() {
        ItemStorage.SIDED.registerForBlockEntity((router, side) ->
                router.getBufferStorage(), ModBlockEntities.MODULAR_ROUTER.get());

        FluidStorage.SIDED.registerForBlockEntity((router, side) ->
                new RouterFluidStorage(router), ModBlockEntities.MODULAR_ROUTER.get());

        team.reborn.energy.api.EnergyStorage.SIDED.registerForBlockEntity((router, side) ->
                router.getEnergyStorage() instanceof team.reborn.energy.api.EnergyStorage fabricEnergy ? fabricEnergy : null,
                ModBlockEntities.MODULAR_ROUTER.get());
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

    public static net.minecraft.server.MinecraftServer getCurrentServer() {
        return currentServer;
    }
}
