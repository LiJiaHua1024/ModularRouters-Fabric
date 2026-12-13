package me.desht.modularrouters.verification;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.block.ModularRouterBlock;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.container.handler.AugmentHandler;
import me.desht.modularrouters.container.handler.BaseModuleHandler.ModuleFilterHandler;
import me.desht.modularrouters.core.ModBlockEntities;
import me.desht.modularrouters.core.ModBlocks;
import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.item.smartfilter.RegexFilter;
import me.desht.modularrouters.logic.compiled.CompiledBreakerModule;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule;
import me.desht.modularrouters.logic.settings.ModuleSettings;
import me.desht.modularrouters.logic.settings.RedstoneBehaviour;
import me.desht.modularrouters.logic.settings.RelativeDirection;
import me.desht.modularrouters.util.Scheduler;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;

/** Deterministic local-server fixture used only by the automated release verification. */
public final class VerificationServerSetup {
    public static final String PROPERTY = "modularrouters.verify.server";
    public static final BlockPos ROUTER_POS = new BlockPos(0, 101, 0);
    public static final BlockPos CHEST_POS = new BlockPos(4, 101, 0);
    public static final BlockPos GLASS_ROUTER_POS = new BlockPos(3, 101, -2);
    public static final BlockPos EXTRUDER_ROUTER_POS = new BlockPos(-3, 101, 0);
    private static final Path ROOT_DIR = FabricLoader.getInstance().getGameDir().getParent();
    private static final Path STATUS_FILE = ROOT_DIR.resolve("verification").resolve("server_assertions_status.txt");
    private static boolean assertionsWritten;

    private VerificationServerSetup() {
    }

    public static boolean enabled() {
        return Boolean.getBoolean(PROPERTY);
    }

    public static void register() {
        if (!enabled()) return;

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerLevel level = server.overworld();
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    level.setBlockAndUpdate(new BlockPos(x, 100, z), Blocks.STONE.defaultBlockState());
                }
            }
            level.setBlockAndUpdate(ROUTER_POS, routerState());
            level.setBlockAndUpdate(CHEST_POS, Blocks.CHEST.defaultBlockState());
            level.setBlockAndUpdate(GLASS_ROUTER_POS, routerState());
            level.setBlockAndUpdate(EXTRUDER_ROUTER_POS, routerState());
            level.setBlockAndUpdate(ROUTER_POS.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(EXTRUDER_ROUTER_POS.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());

            level.getBlockEntity(ROUTER_POS, ModBlockEntities.MODULAR_ROUTER.get()).ifPresent(router -> {
                ItemStack senderModule = moduleWithRedstone(ModItems.SENDER_MODULE_2, RelativeDirection.NONE, true);
                senderModule.set(ModDataComponents.MODULE_TARGET_LIST.get(), new me.desht.modularrouters.logic.ModuleTargetList(
                        List.of(new me.desht.modularrouters.logic.ModuleTarget(level, CHEST_POS, Direction.UP))));
                router.getModules().setStackInSlot(0, senderModule);
                router.getModules().setStackInSlot(1, moduleWithRedstone(ModItems.FLUID_MODULE, RelativeDirection.UP, false));
                router.getModules().setStackInSlot(2, moduleWithRedstone(ModItems.ENERGY_DISTRIBUTOR_MODULE, RelativeDirection.NONE, false));
                router.getModules().setStackInSlot(3, moduleWithRedstone(ModItems.BREAKER_MODULE, RelativeDirection.UP, false));
                ItemStack extruderModule = moduleWithRedstone(ModItems.EXTRUDER_MODULE_1, RelativeDirection.NONE, false);
                new AugmentHandler(extruderModule, null).insertItem(1, ModItems.REGULATOR_AUGMENT.toStack(), false);
                router.getModules().setStackInSlot(4, extruderModule);
                ItemStack vacuumModule = moduleWithRedstone(ModItems.VACUUM_MODULE, RelativeDirection.UP, false);
                new AugmentHandler(vacuumModule, null).insertItem(1, ModItems.XP_VACUUM_AUGMENT.toStack(), false);
                router.getModules().setStackInSlot(5, vacuumModule);
                ((me.desht.modularrouters.porting.items.ItemStackHandler) router.getUpgrades()).setStackInSlot(1, camouflage(Blocks.STONE_BRICKS));
                router.insertBuffer(new ItemStack(Items.STONE, 16));
            });
            level.getBlockEntity(GLASS_ROUTER_POS, ModBlockEntities.MODULAR_ROUTER.get()).ifPresent(router ->
                    ((me.desht.modularrouters.porting.items.ItemStackHandler) router.getUpgrades()).setStackInSlot(0, camouflage(Blocks.GLASS)));
            level.getBlockEntity(EXTRUDER_ROUTER_POS, ModBlockEntities.MODULAR_ROUTER.get()).ifPresent(router -> {
                router.getModules().setStackInSlot(0, moduleWithRedstone(ModItems.EXTRUDER_MODULE_1, RelativeDirection.FRONT, false));
                router.insertBuffer(new ItemStack(Items.STONE, 3));
            });
            if (FabricLoader.getInstance().isModLoaded("patchouli")) {
                var holder = server.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("modularrouters:guide_book"))
                        .orElseThrow(() -> new IllegalStateException("modularrouters:guide_book recipe missing with Patchouli loaded"));
                var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1,
                        List.of(new ItemStack(Items.BOOK), ModItems.BLANK_MODULE.toStack()));
                @SuppressWarnings("unchecked")
                var recipe = (net.minecraft.world.item.crafting.Recipe<net.minecraft.world.item.crafting.CraftingInput>) holder.value();
                require(recipe.matches(input, level), "modularrouters:guide_book recipe did not match book + blank module");
                ItemStack crafted = recipe.assemble(input, level.registryAccess());
                require(!crafted.isEmpty() && "patchouli:guide_book".equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(crafted.getItem()).toString()),
                        "modularrouters:guide_book assembled unexpected stack: " + crafted);
                ModularRouters.LOGGER.info("[MR_VERIFY] patchouliGuideBookRecipeCraft: PASS");
            }
            ModularRouters.LOGGER.info("[MR_VERIFY] server fixture ready at {}", ROUTER_POS);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if ((server.getTickCount() & 31) == 0) {
                server.overworld().getBlockEntity(ROUTER_POS, ModBlockEntities.MODULAR_ROUTER.get()).ifPresent(router -> {
                    if (router.getBufferItemStack().isEmpty() || router.getBufferItemStack().getCount() < 4) {
                        router.extractBuffer(router.getBufferItemStack().getCount());
                        router.insertBuffer(new ItemStack(Items.STONE, 16));
                    }
                });
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerLevel level = server.overworld();
            Scheduler.server().schedule(() -> {
                handler.player.teleportTo(level, 0.5, 101.0, 4.0, 180.0f, 12.0f);
                handler.player.getInventory().setItem(0, ModItems.ENERGY_UPGRADE.toStack());
                handler.player.getInventory().setItem(1, ModItems.BULK_ITEM_FILTER.toStack());
                if (FabricLoader.getInstance().isModLoaded("patchouli")) {
                    handler.player.getInventory().setItem(2, me.desht.modularrouters.recipe.GuideBookRecipe.makeGuideBook());
                }
                handler.player.getInventory().selected = 0;
                ModularRouters.LOGGER.info("[MR_VERIFY] joined client positioned and equipped");
            }, 20);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                Scheduler.server().schedule(() -> writeAssertions(server), 20));
    }

    private static net.minecraft.world.level.block.state.BlockState routerState() {
        return ModBlocks.MODULAR_ROUTER.get().defaultBlockState().setValue(ModularRouterBlock.FACING, Direction.NORTH);
    }

    private static ItemStack camouflage(net.minecraft.world.level.block.Block block) {
        ItemStack stack = ModItems.CAMOUFLAGE_UPGRADE.toStack();
        stack.set(ModDataComponents.CAMOUFLAGE.get(), block.defaultBlockState());
        return stack;
    }

    private static ItemStack moduleWithRedstone(Supplier<? extends Item> moduleItem, RelativeDirection direction, boolean regexFilter) {
        ItemStack stack = moduleItem.get().getDefaultInstance();
        ModuleSettings settings = stack.getOrDefault(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettings.DEFAULT);
        stack.set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), new ModuleSettings(
                settings.flags(), direction, settings.termination(), settings.redstoneBehaviour(), settings.regulatorAmount()));

        AugmentHandler augments = new AugmentHandler(stack, null);
        augments.insertItem(0, ModItems.REDSTONE_AUGMENT.toStack(), false);

        if (regexFilter) {
            ModuleFilterHandler filters = new ModuleFilterHandler(stack, null);
            filters.setStackInSlot(0, RegexFilter.MAX_SIZE > 0 ? ModItems.REGEX_FILTER.toStack() : ItemStack.EMPTY);
            filters.save();
        }
        return stack;
    }

    private static void writeAssertions(net.minecraft.server.MinecraftServer server) {
        if (assertionsWritten) return;
        assertionsWritten = true;
        try {
            ModularRouterBlockEntity router = server.overworld().getBlockEntity(ROUTER_POS, ModBlockEntities.MODULAR_ROUTER.get())
                    .orElseThrow(() -> new IllegalStateException("router missing"));
            require(router.getRedstoneBehaviour() == RedstoneBehaviour.HIGH, "router redstone behaviour not HIGH: " + router.getRedstoneBehaviour());
            require(router.getUpgrades().getStackInSlot(0).is(ModItems.ENERGY_UPGRADE.get()), "energy upgrade was not inserted through router GUI");

            ItemStack sender = router.getModules().getStackInSlot(0);
            ModuleSettings senderSettings = sender.getOrDefault(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettings.DEFAULT);
            require(senderSettings.flags().whiteList(), "sender whitelist click did not sync");
            require(senderSettings.redstoneBehaviour() == RedstoneBehaviour.HIGH, "sender redstone click did not sync: " + senderSettings.redstoneBehaviour());
            require(senderSettings.flags().matchItemTags(), "sender match-item-tags click did not sync");
            require(!senderSettings.flags().matchComponents(), "sender match-components changed when match-item-tags was clicked");
            ModularRouters.LOGGER.info("[MR_VERIFY] senderMatchItemTagsButtonSync: PASS");
            ModuleFilterHandler filters = new ModuleFilterHandler(sender, router);
            require(filters.getStackInSlot(0).is(ModItems.REGEX_FILTER.get()), "regex filter missing from sender slot 0");
            require(filters.getStackInSlot(1).is(ModItems.BULK_ITEM_FILTER.get()), "bulk filter was not inserted through module GUI");
            require(RegexFilter.getRegexList(filters.getStackInSlot(0)).contains("^stone"), "regex text edit did not sync to server");
            if (FabricLoader.getInstance().isModLoaded("emi") || FabricLoader.getInstance().isModLoaded("jei")) {
                require(filters.getStackInSlot(2).is(Items.GOLD_INGOT), "Ghost drop into sender filter slot 2 did not sync to server");
                var bulkHandler = new me.desht.modularrouters.container.handler.BaseModuleHandler.BulkFilterHandler(filters.getStackInSlot(1), null);
                require(bulkHandler.getStackInSlot(0).is(Items.IRON_INGOT), "Ghost drop into bulk filter slot 0 did not sync to server");
                ModularRouters.LOGGER.info("[MR_VERIFY] {}GhostDropServerSync: PASS",
                        FabricLoader.getInstance().isModLoaded("emi") ? "emi" : "jei");
            }

            ItemStack fluid = router.getModules().getStackInSlot(1);
            CompiledFluidModule.FluidModuleSettings fluidSettings = fluid.getOrDefault(ModDataComponents.FLUID_SETTINGS.get(), CompiledFluidModule.FluidModuleSettings.DEFAULT);
            require(fluidSettings.maxTransfer() == 500, "fluid max transfer not 500 on server: " + fluidSettings.maxTransfer());

            ItemStack breaker = router.getModules().getStackInSlot(3);
            CompiledBreakerModule.BreakerSettings breakerSettings = breaker.getOrDefault(ModDataComponents.BREAKER_SETTINGS.get(), CompiledBreakerModule.BreakerSettings.DEFAULT);
            require(breakerSettings.matchType() == CompiledBreakerModule.MatchType.BLOCK, "breaker match-type click did not sync: " + breakerSettings.matchType());

            ItemStack extruder = router.getModules().getStackInSlot(4);
            ModuleSettings extruderSettings = extruder.getOrDefault(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettings.DEFAULT);
            require(extruderSettings.flags().whiteList(), "extruder whitelist click did not sync");
            require(extruderSettings.regulatorAmount() == 3, "pending extruder regulator edit did not flush on close: " + extruderSettings.regulatorAmount());
            ModularRouters.LOGGER.info("[MR_VERIFY] modulePendingSettingsFlushOnEsc: PASS");

            writeStatus("OK");
            ModularRouters.LOGGER.info("[MR_VERIFY] server GUI synchronization assertions passed");
        } catch (Throwable t) {
            writeStatus("FAILED: " + t.getMessage());
            ModularRouters.LOGGER.error("[MR_VERIFY] server GUI synchronization assertions failed", t);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static void writeStatus(String result) {
        try {
            Files.createDirectories(STATUS_FILE.getParent());
            Files.writeString(STATUS_FILE, result + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ModularRouters.LOGGER.error("[MR_VERIFY] could not write server assertion status", e);
        }
    }
}
