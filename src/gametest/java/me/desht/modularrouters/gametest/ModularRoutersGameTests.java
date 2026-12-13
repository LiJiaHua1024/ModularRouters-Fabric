package me.desht.modularrouters.gametest;

import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.container.handler.BaseModuleHandler.BulkFilterHandler;
import me.desht.modularrouters.container.handler.BaseModuleHandler.ModuleFilterHandler;
import me.desht.modularrouters.core.ModBlocks;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.gametest.RouterGameTestHelper.ModuleSettingsBuilder;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.item.smartfilter.InspectionFilter;
import me.desht.modularrouters.item.smartfilter.ModFilter;
import me.desht.modularrouters.item.smartfilter.TagFilter;
import me.desht.modularrouters.item.upgrade.SecurityUpgrade.SecurityList;
import me.desht.modularrouters.item.upgrade.SyncUpgrade;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule.DistributorSettings;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule.FluidModuleSettings;
import me.desht.modularrouters.logic.filter.matchers.InspectionMatcher.Comparison;
import me.desht.modularrouters.logic.filter.matchers.InspectionMatcher.ComparisonList;
import me.desht.modularrouters.logic.filter.matchers.InspectionMatcher.InspectionOp;
import me.desht.modularrouters.logic.filter.matchers.InspectionMatcher.InspectionSubject;
import me.desht.modularrouters.logic.settings.ModuleFlags;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule.DistributionStrategy;
import me.desht.modularrouters.logic.settings.RedstoneBehaviour;
import me.desht.modularrouters.logic.settings.RelativeDirection;
import me.desht.modularrouters.logic.settings.TransferDirection;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.List;
import java.util.UUID;

import static me.desht.modularrouters.gametest.RouterGameTestHelper.placeChest;
import static me.desht.modularrouters.gametest.RouterGameTestHelper.placeRouter;

public class ModularRoutersGameTests implements FabricGameTest {
    private static void putModuleFilter(net.minecraft.world.item.ItemStack moduleStack,
                                        me.desht.modularrouters.block.tile.ModularRouterBlockEntity router,
                                        net.minecraft.world.item.ItemStack filterStack) {
        ModuleFilterHandler handler = new ModuleFilterHandler(moduleStack, router);
        handler.setStackInSlot(0, filterStack);
        handler.save();
    }

    private static net.minecraft.world.item.ItemStack bulkFilter(net.minecraft.world.item.ItemStack contents) {
        net.minecraft.world.item.ItemStack filter = ModItems.BULK_ITEM_FILTER.toStack();
        BulkFilterHandler handler = new BulkFilterHandler(filter, null);
        handler.setStackInSlot(0, contents);
        handler.save();
        return filter;
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void senderMk1TransfersToAdjacentChest(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 64)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "first transfer"))
                .thenIdle(router.routerTicks(2))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 3, "continued transfer"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void senderMk2TransfersToRemoteTarget(GameTestHelper helper) {
        var router = placeRouter(helper, 4, 4, 4);
        ChestBlockEntity chest = placeChest(helper, 1, 1, 1);
        router.addTargetedModule(ModItems.SENDER_MODULE_2, 1, 1, 1, Direction.UP);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 8)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "remote transfer"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void senderMk3TransfersToRemoteTarget(GameTestHelper helper) {
        var router = placeRouter(helper, 4, 4, 4);
        ChestBlockEntity chest = placeChest(helper, 1, 1, 1);
        router.addTargetedModule(ModItems.SENDER_MODULE_3, 1, 1, 1, Direction.UP);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 8)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "remote transfer"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void pullerAndSenderMoveAcrossChests(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity source = placeChest(helper, 1, 2, 1);
        ChestBlockEntity destination = placeChest(helper, 1, 1, 2);
        router.addDirectionalModule(ModItems.PULLER_MODULE_1, RelativeDirection.UP);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.BACK);
        source.setItem(0, new ItemStack(Items.APPLE, 8));

        helper.startSequence()
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(destination.countItem(Items.APPLE), 1, "first pipelined transfer"))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(destination.countItem(Items.APPLE), 2, "sender output");
                    helper.assertValueEqual(source.countItem(Items.APPLE), 6, "source remainder");
                    helper.assertValueEqual(router.getBuffer().getCount() + source.countItem(Items.APPLE) + destination.countItem(Items.APPLE), 8, "item duplication/loss");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void pullerHonoursHighRedstoneMode(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity source = placeChest(helper, 1, 2, 1);
        source.setItem(0, new ItemStack(Items.APPLE, 4));
        router.addDirectionalModule(ModItems.PULLER_MODULE_1, RelativeDirection.UP);
        router.modifyModuleSettings(0, settings -> settings.redstone(RedstoneBehaviour.HIGH));

        helper.startSequence()
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertTrue(router.getBuffer().isEmpty(), "module ran without redstone"))
                .thenExecute(() -> helper.setBlock(2, 1, 1, Blocks.REDSTONE_BLOCK))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertTrue(router.getBuffer().is(Items.APPLE), "module did not run when powered"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void dropperDropsBufferedItems(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.DROPPER_MODULE, RelativeDirection.UP);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.DIAMOND)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(router::assertBufferEmpty)
                .thenExecute(() -> helper.assertItemEntityPresent(Items.DIAMOND, new BlockPos(1, 2, 1), 1.0))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void vacuumPicksUpItems(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.VACUUM_MODULE, RelativeDirection.UP);
        helper.spawnItem(Items.DIAMOND, 1.5f, 3.0f, 1.5f);

        helper.startSequence()
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> router.assertBuffer(Items.DIAMOND, 1))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void voidModuleDeletesFilteredBufferItems(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addModule(ModItems.VOID_MODULE.get().getDefaultInstance());

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 4)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> router.assertBuffer(Items.APPLE, 3))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void placerPlacesBufferedBlock(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.PLACER_MODULE, RelativeDirection.UP);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.COBBLESTONE)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.COBBLESTONE, 1, 2, 1);
                    router.assertBufferEmpty();
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void breakerBreaksBlockIntoRouter(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.setBlock(1, 2, 1, Blocks.STONE);
        router.addDirectionalModule(ModItems.BREAKER_MODULE, RelativeDirection.UP);

        helper.startSequence()
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertBlockNotPresent(Blocks.STONE, 1, 2, 1);
                    helper.assertTrue(router.getBuffer().is(Items.COBBLESTONE), "broken block drops were not captured");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void distributorRoundRobinAlternatesTargets(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity first = placeChest(helper, 1, 1, 2);
        ChestBlockEntity second = placeChest(helper, 2, 1, 1);
        router.addTargetedModule(ModItems.DISTRIBUTOR_MODULE, java.util.List.of(
                router.target(1, 1, 2, Direction.UP), router.target(2, 1, 1, Direction.UP)));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 4)))
                .thenIdle(router.routerTicks(2))
                .thenExecute(() -> {
                    helper.assertValueEqual(first.countItem(Items.APPLE), 1, "round robin first chest");
                    helper.assertValueEqual(second.countItem(Items.APPLE), 1, "round robin second chest");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void distributorPullModeCollectsTargets(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity first = placeChest(helper, 1, 1, 2);
        ChestBlockEntity second = placeChest(helper, 2, 1, 1);
        first.setItem(0, new ItemStack(Items.APPLE));
        second.setItem(0, new ItemStack(Items.APPLE));
        var module = router.addTargetedModule(ModItems.DISTRIBUTOR_MODULE, java.util.List.of(
                router.target(1, 1, 2, Direction.UP), router.target(2, 1, 1, Direction.UP)));
        module.set(ModDataComponents.DISTRIBUTOR_SETTINGS.get(),
                new DistributorSettings(DistributionStrategy.ROUND_ROBIN, TransferDirection.TO_ROUTER));
        router.modifyModule(0, stack -> stack.set(ModDataComponents.DISTRIBUTOR_SETTINGS.get(),
                new DistributorSettings(DistributionStrategy.ROUND_ROBIN, TransferDirection.TO_ROUTER)));

        helper.startSequence()
                .thenIdle(router.routerTicks(2))
                .thenExecute(() -> {
                    helper.assertValueEqual(router.getBuffer().getCount(), 2, "distributor pulled item count");
                    helper.assertTrue(first.countItem(Items.APPLE) == 0 && second.countItem(Items.APPLE) == 0,
                            "distributor did not empty both source chests");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void regulatorAugmentPreservesConfiguredRemainder(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addModule(ModItems.VOID_MODULE.get().getDefaultInstance());
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.REGULATOR_AUGMENT.toStack(), false));
        router.modifyModuleSettings(0, settings -> settings.regulated(2));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 5)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> router.assertBuffer(Items.APPLE, 4))
                .thenIdle(router.routerTicks(2))
                .thenExecute(() -> router.assertBuffer(Items.APPLE, 2))
                .thenSucceed();
    }
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void bulkItemFilterWhitelistRestrictsSender(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyModuleSettings(0, settings -> settings.flags(new ModuleFlags(true, true, false, false, false)));
        router.modifyModule(0, module -> putModuleFilter(module, router.router(), bulkFilter(new ItemStack(Items.APPLE))));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.DIAMOND)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.DIAMOND), 0, "non-whitelisted diamond transferred");
                    router.assertBuffer(Items.DIAMOND, 1);
                    router.clearBuffer();
                    router.insertBuffer(new ItemStack(Items.APPLE));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "whitelisted apple did not transfer"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void modFilterWhitelistMatchesModNamespace(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyModuleSettings(0, settings -> settings.flags(new ModuleFlags(true, true, false, false, false)));
        router.modifyModule(0, module -> {
            net.minecraft.world.item.ItemStack filter = ModItems.MOD_FILTER.toStack();
            ModFilter.setModList(filter, List.of("minecraft"));
            putModuleFilter(module, router.router(), filter);
        });

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(ModItems.BLANK_MODULE.get())))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(ModItems.BLANK_MODULE.get()), 0, "modularrouters item passed minecraft-only filter");
                    router.clearBuffer();
                    router.insertBuffer(new ItemStack(Items.APPLE));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "minecraft item did not pass mod filter"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void tagFilterWhitelistMatchesItemTag(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyModuleSettings(0, settings -> settings.flags(new ModuleFlags(true, true, false, false, false)));
        router.modifyModule(0, module -> {
            net.minecraft.world.item.ItemStack filter = ModItems.TAG_FILTER.toStack();
            TagFilter.setTagList(filter, List.of(net.minecraft.tags.ItemTags.LOGS));
            putModuleFilter(module, router.router(), filter);
        });

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.STONE)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.STONE), 0, "stone passed log-only filter");
                    router.clearBuffer();
                    router.insertBuffer(new ItemStack(Items.OAK_LOG));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.OAK_LOG), 1, "log did not pass tag filter"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void inspectionFilterMatchesFoodValue(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyModuleSettings(0, settings -> settings.flags(new ModuleFlags(true, true, false, false, false)));
        router.modifyModule(0, module -> {
            net.minecraft.world.item.ItemStack filter = ModItems.INSPECTION_FILTER.toStack();
            InspectionFilter.setComparisonList(filter,
                    new ComparisonList(List.of(new Comparison(InspectionSubject.FOOD, InspectionOp.GE, 4)), false));
            putModuleFilter(module, router.router(), filter);
        });

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.DIAMOND)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.DIAMOND), 0, "non-food item passed food filter");
                    router.clearBuffer();
                    router.insertBuffer(new ItemStack(Items.APPLE));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "food item did not pass inspection filter"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void fluidModulePicksUpWaterIntoBucket(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.setBlock(1, 2, 1, Blocks.WATER);
        router.addDirectionalModule(ModItems.FLUID_MODULE, RelativeDirection.UP);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.BUCKET)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertBlockNotPresent(Blocks.WATER, 1, 2, 1);
                    helper.assertTrue(router.getBuffer().is(Items.WATER_BUCKET), "water was not collected into bucket");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void fluidModulePoursWaterFromBucket(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        net.minecraft.world.item.ItemStack module = ModItems.FLUID_MODULE.toStack();
        module.set(ModDataComponents.FLUID_SETTINGS.get(), new FluidModuleSettings(0, TransferDirection.FROM_ROUTER, false, false));
        module.set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().facing(RelativeDirection.FRONT).build());
        router.addModule(module);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.WATER_BUCKET)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.WATER, 1, 1, 0);
                    helper.assertTrue(router.getBuffer().is(Items.BUCKET), "empty bucket was not returned to router");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void energyOutputTransfersBetweenRouters(GameTestHelper helper) {
        var source = placeRouter(helper, 1, 1, 1);
        var target = placeRouter(helper, 1, 1, 0);
        source.addUpgrade(ModItems.ENERGY_UPGRADE.toStack());
        target.addUpgrade(ModItems.ENERGY_UPGRADE.toStack());
        source.addDirectionalModule(ModItems.ENERGY_OUTPUT_MODULE, RelativeDirection.FRONT);

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(me.desht.modularrouters.porting.capabilities.Capabilities.findBlock(helper.getLevel(), me.desht.modularrouters.porting.capabilities.Capabilities.EnergyStorage.BLOCK, helper.absolutePos(new BlockPos(1, 1, 0)), Direction.SOUTH) != null, "target energy capability missing");
                    helper.assertValueEqual(source.router().getEnergyStorage().receiveEnergy(1000, false), 1000, "source charge");
                })
                .thenIdle(source.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertTrue(target.router().getEnergyStorage().getEnergyStored() > 0, "target received no energy");
                    helper.assertTrue(source.router().getEnergyStorage().getEnergyStored() < 1000, "source lost no energy");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void upgradesAffectRouterCompilation(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        BlockPos framePos = new BlockPos(2, 1, 1);
        helper.setBlock(framePos, ModBlocks.TEMPLATE_FRAME.get());
        var frame = (me.desht.modularrouters.block.tile.TemplateFrameBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(framePos));
        frame.setCamouflage(Blocks.GLOWSTONE.defaultBlockState());
        frame.setExtendedMimic(true);
        net.minecraft.world.item.ItemStack camo = ModItems.CAMOUFLAGE_UPGRADE.toStack();
        camo.set(ModDataComponents.CAMOUFLAGE.get(), Blocks.STONE.defaultBlockState());
        net.minecraft.world.item.ItemStack sync = ModItems.SYNC_UPGRADE.toStack();
        SyncUpgrade.setTunedValue(sync, 7);
        GameProfile trustedProfile = new GameProfile(UUID.randomUUID(), "trusted");
        net.minecraft.world.item.ItemStack security = ModItems.SECURITY_UPGRADE.toStack();
        security.set(ModDataComponents.SECURITY_LIST.get(), new SecurityList(List.of(new ResolvableProfile(trustedProfile))));

        helper.startSequence()
                .thenExecute(() -> {
                    router.addUpgrade(camo);
                    router.addUpgrade(sync);
                    router.addUpgrade(security);
                    router.addUpgrade(ModItems.MUFFLER_UPGRADE.toStack(2));
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(router.router().getCamouflage() != null && router.router().getCamouflage().is(Blocks.STONE), "camouflage upgrade not compiled");
                    helper.assertValueEqual(router.router().getTunedSyncValue(), 7, "sync tuning");
                    helper.assertTrue(router.router().isPermitted(net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel(), trustedProfile)), "trusted player denied");
                    helper.assertFalse(router.router().isPermitted(net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "stranger"))), "stranger permitted");
                    helper.assertValueEqual(helper.getLevel().getLightEmission(helper.absolutePos(framePos)), 15, "template frame positional light emission");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void persistenceRoundTripPreservesModulesAndSettings(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyModuleSettings(0, settings -> settings.redstone(RedstoneBehaviour.HIGH).regulated(3));
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.STACK_AUGMENT.toStack(2), false));
        router.insertBuffer(new ItemStack(Items.APPLE, 5));

        helper.startSequence()
                .thenExecute(() -> {
                    var tag = router.router().saveWithFullMetadata(helper.getLevel().registryAccess());
                    ModularRouterBlockEntity copy = new ModularRouterBlockEntity(router.router().getBlockPos(), router.router().getBlockState());
                    copy.setLevel(helper.getLevel());
                    copy.loadWithComponents(tag, helper.getLevel().registryAccess());
                    helper.assertTrue(copy.getBufferItemStack().is(Items.APPLE), "buffer item lost");
                    helper.assertValueEqual(copy.getBufferItemStack().getCount(), 5, "buffer count changed");
                    net.minecraft.world.item.ItemStack module = copy.getModules().getStackInSlot(0);
                    helper.assertTrue(module.is(ModItems.SENDER_MODULE_1.get()), "module item lost");
                    helper.assertValueEqual(me.desht.modularrouters.item.module.ModuleItem.getCommonSettings(module).redstoneBehaviour(), RedstoneBehaviour.HIGH, "module redstone setting changed");
                    helper.assertValueEqual(me.desht.modularrouters.item.module.ModuleItem.getCommonSettings(module).regulatorAmount(), 3, "module regulator setting changed");
                    helper.assertValueEqual(module.getOrDefault(ModDataComponents.AUGMENTS.get(), net.minecraft.world.item.component.ItemContainerContents.EMPTY).stream().filter(s -> s.is(ModItems.STACK_AUGMENT.get())).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum(), 2, "augments changed");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void fullOrMissingTargetDoesNotCrashOrDuplicate(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
        router.addTargetedModule(ModItems.SENDER_MODULE_2, 1, 2, 1, Direction.UP);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 2)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> router.assertBuffer(Items.APPLE, 2))
                .thenExecute(() -> helper.destroyBlock(new BlockPos(1, 2, 1)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> router.assertBuffer(Items.APPLE, 2))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void breakingConfiguredRouterDropsExactContentsWithoutDuplication(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.addUpgrade(ModItems.SPEED_UPGRADE.toStack(2));
        router.insertBuffer(new ItemStack(Items.APPLE, 5));
        BlockPos abs = helper.absolutePos(new BlockPos(1, 1, 1));

        helper.startSequence()
                .thenExecute(() -> helper.assertTrue(router.router().getFakePlayer().gameMode.destroyBlock(abs), "router was not broken"))
                .thenIdle(3)
                .thenExecute(() -> {
                    var drops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                            new net.minecraft.world.phys.AABB(abs).inflate(2.0));
                    int apples = drops.stream().map(net.minecraft.world.entity.item.ItemEntity::getItem)
                            .filter(stack -> stack.is(Items.APPLE)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum();
                    helper.assertValueEqual(apples, 5, "buffer drop count");
                    var routerDrops = drops.stream().map(net.minecraft.world.entity.item.ItemEntity::getItem)
                            .filter(stack -> stack.is(ModBlocks.MODULAR_ROUTER.get().asItem())).toList();
                    helper.assertValueEqual(routerDrops.size(), 1, "router item drop count");
                    net.minecraft.world.item.ItemStack routerDrop = routerDrops.get(0);
                    helper.assertValueEqual(routerDrop.getOrDefault(ModDataComponents.SAVED_MODULES.get(), net.minecraft.world.item.component.ItemContainerContents.EMPTY)
                            .stream().filter(stack -> stack.is(ModItems.SENDER_MODULE_1.get())).count(), 1L, "saved module count");
                    helper.assertValueEqual(routerDrop.getOrDefault(ModDataComponents.SAVED_UPGRADES.get(), net.minecraft.world.item.component.ItemContainerContents.EMPTY)
                            .stream().filter(stack -> stack.is(ModItems.SPEED_UPGRADE.get())).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum(), 2, "saved upgrade count");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void invalidSyncTuningDoesNotCrashRouter(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        net.minecraft.world.item.ItemStack sync = ModItems.SYNC_UPGRADE.toStack();
        SyncUpgrade.setTunedValue(sync, -100);
        router.addUpgrade(sync);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(router.router().getTunedSyncValue(), 0, "invalid sync tuning was not clamped");
                    helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "router stopped transferring after invalid sync tuning");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void speedAndStackUpgradesIncreaseThroughput(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.addUpgrade(ModItems.SPEED_UPGRADE.toStack(9));
        router.addUpgrade(ModItems.STACK_UPGRADE.toStack(2));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 64)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.APPLE), 4, "stack-upgraded transfer amount");
                    helper.assertTrue(router.router().getTickRate() <= 2, "speed upgrades did not reduce tick rate");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void rangeDownAugmentLimitsSenderRange(GameTestHelper helper) {
        var router = placeRouter(helper, 3, 4, 3);
        placeChest(helper, 0, 1, 0);
        router.addTargetedModule(ModItems.SENDER_MODULE_2, 0, 1, 0, Direction.UP);
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.RANGE_DOWN_AUGMENT.toStack(22), false));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 64)))
                .thenIdle(router.routerTicks(2))
                .thenExecute(() -> {
                    helper.assertContainerEmpty(new BlockPos(0, 1, 0));
                    router.assertBuffer(Items.APPLE, 64);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void pickupDelayAugmentMarksDroppedItems(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.DROPPER_MODULE, RelativeDirection.UP);
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.PICKUP_DELAY_AUGMENT.toStack(2), false));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.DIAMOND)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    var item = helper.findOneEntity(net.minecraft.world.entity.EntityType.ITEM);
                    helper.assertTrue(item.hasPickUpDelay(), "pickup delay augment did not set item delay");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void bulkItemFilterBlacklistBlocksConfiguredItem(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyModule(0, module -> putModuleFilter(module, router.router(), bulkFilter(new ItemStack(Items.DIAMOND))));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.DIAMOND)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.DIAMOND), 0, "blacklisted diamond transferred");
                    router.clearBuffer();
                    router.insertBuffer(new ItemStack(Items.APPLE));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "unlisted apple blocked by blacklist"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void energyDistributorDistributesToTargets(GameTestHelper helper) {
        var source = placeRouter(helper, 1, 1, 1);
        var first = placeRouter(helper, 1, 1, 2);
        var second = placeRouter(helper, 2, 1, 1);
        source.addUpgrade(ModItems.ENERGY_UPGRADE.toStack());
        first.addUpgrade(ModItems.ENERGY_UPGRADE.toStack());
        second.addUpgrade(ModItems.ENERGY_UPGRADE.toStack());
        source.addTargetedModule(ModItems.ENERGY_DISTRIBUTOR_MODULE, List.of(
                source.target(1, 1, 2, Direction.UP), source.target(2, 1, 1, Direction.UP)));

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> helper.assertValueEqual(source.router().getEnergyStorage().receiveEnergy(1000, false), 1000, "source charge"))
                .thenIdle(source.routerTicks(1))
                .thenExecute(() -> {
                    int sourceEnergy = source.router().getEnergyStorage().getEnergyStored();
                    int firstEnergy = first.router().getEnergyStorage().getEnergyStored();
                    int secondEnergy = second.router().getEnergyStorage().getEnergyStored();
                    helper.assertTrue(firstEnergy > 0, "first target received no energy");
                    helper.assertTrue(secondEnergy > 0, "second target received no energy");
                    helper.assertTrue(sourceEnergy < 1000, "source lost no energy");
                    helper.assertValueEqual(sourceEnergy + firstEnergy + secondEnergy, 1000, "energy conservation");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void mufflerUpgradeSuppressesActiveState(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.addUpgrade(ModItems.MUFFLER_UPGRADE.toStack(3));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertFalse(helper.getBlockState(new BlockPos(1, 1, 1)).getValue(me.desht.modularrouters.block.ModularRouterBlock.ACTIVE), "muffled router became visually active"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void blastUpgradeProtectsRouterFromExplosion(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addUpgrade(ModItems.BLAST_UPGRADE.toStack());

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    BlockPos abs = helper.absolutePos(new BlockPos(1, 1, 1));
                    helper.getLevel().explode(null, abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5,
                            4.0f, false, net.minecraft.world.level.Level.ExplosionInteraction.BLOCK);
                })
                .thenIdle(2)
                .thenExecute(() -> helper.assertBlockPresent(ModBlocks.MODULAR_ROUTER.get(), 1, 1, 1))
                .thenSucceed();
    }


    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void pullerMk2TransfersFromRemoteTarget(GameTestHelper helper) {
        var router = placeRouter(helper, 4, 4, 4);
        ChestBlockEntity chest = placeChest(helper, 1, 1, 1);
        chest.setItem(0, new ItemStack(Items.APPLE, 8));
        router.addTargetedModule(ModItems.PULLER_MODULE_2, 1, 1, 1, Direction.UP);

        helper.startSequence()
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    router.assertBuffer(Items.APPLE, 1);
                    helper.assertValueEqual(chest.countItem(Items.APPLE), 7, "remote pull source remainder");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1500)
    public void senderMk3TransfersAcrossDimensions(GameTestHelper helper) {
        var router = placeRouter(helper, 4, 4, 4);
        BlockPos rel = new BlockPos(1, 1, 1);
        BlockPos abs = helper.absolutePos(rel);
        net.minecraft.server.level.ServerLevel nether = helper.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        BlockPos netherPos = new BlockPos(abs.getX(), 100, abs.getZ());
        nether.setBlock(netherPos, Blocks.CHEST.defaultBlockState(), 3);
        ChestBlockEntity chest = (ChestBlockEntity) nether.getBlockEntity(netherPos);
        net.minecraft.world.item.ItemStack module = router.addTargetedModule(ModItems.SENDER_MODULE_3, List.of(new me.desht.modularrouters.logic.ModuleTarget(
                net.minecraft.core.GlobalPos.of(net.minecraft.world.level.Level.NETHER, netherPos), Direction.UP, "")));

        helper.startSequence()
                .thenExecute(() -> {
                    router.insertBuffer(new ItemStack(Items.ENDER_PEARL, 3));
                    var compiled = new me.desht.modularrouters.logic.compiled.CompiledSenderModule3(router.router(), module.copy());
                    helper.assertTrue(compiled.execute(router.router()), "cross-dimensional sender did not execute");
                    helper.assertValueEqual(chest.countItem(Items.ENDER_PEARL), 1, "cross-dimensional transfer count");
                    router.assertBuffer(Items.ENDER_PEARL, 2);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void senderMk3UnloadedTargetDoesNotLoadChunkOrTransfer(GameTestHelper helper) {
        var router = placeRouter(helper, 4, 4, 4);
        net.minecraft.server.level.ServerLevel nether = helper.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        BlockPos unloadedPos = new BlockPos(1_000_000, 100, 1_000_000);
        net.minecraft.world.item.ItemStack module = router.addTargetedModule(ModItems.SENDER_MODULE_3, List.of(new me.desht.modularrouters.logic.ModuleTarget(
                net.minecraft.core.GlobalPos.of(net.minecraft.world.level.Level.NETHER, unloadedPos), Direction.UP, "")));

        helper.startSequence()
                .thenExecute(() -> {
                    router.insertBuffer(new ItemStack(Items.ENDER_PEARL, 2));
                    var compiled = new me.desht.modularrouters.logic.compiled.CompiledSenderModule3(router.router(), module.copy());
                    helper.assertTrue(compiled.getTarget() != null, "unloaded cross-dimensional target missing");
                    helper.assertTrue(!compiled.execute(router.router()), "unloaded cross-dimensional target transferred");
                    helper.assertTrue(!nether.getChunkSource().hasChunk(unloadedPos.getX() >> 4, unloadedPos.getZ() >> 4),
                            "unloaded cross-dimensional target was chunk-loaded by capability query");
                    router.assertBuffer(Items.ENDER_PEARL, 2);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void breakerCannotBreakBedrock(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.setBlock(1, 2, 1, Blocks.BEDROCK);
        router.addDirectionalModule(ModItems.BREAKER_MODULE, RelativeDirection.UP);

        helper.startSequence()
                .thenIdle(router.routerTicks(2))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.BEDROCK, 1, 2, 1);
                    router.assertBufferEmpty();
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1600)
    public void extruderMk1ExtendsAndRetractsWithoutDuplication(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.EXTRUDER_MODULE_1, RelativeDirection.UP);
        helper.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.STONE, 3)))
                .thenIdle(router.routerTicks(3) + 5)
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.STONE, 1, 2, 1);
                    helper.assertBlockPresent(Blocks.STONE, 1, 3, 1);
                    helper.assertBlockPresent(Blocks.STONE, 1, 4, 1);
                    router.assertBufferEmpty();
                })
                .thenExecute(() -> helper.setBlock(0, 1, 1, Blocks.AIR))
                .thenIdle(router.routerTicks(3) + 5)
                .thenExecute(() -> {
                    helper.assertBlockNotPresent(Blocks.STONE, 1, 2, 1);
                    helper.assertBlockNotPresent(Blocks.STONE, 1, 3, 1);
                    helper.assertBlockNotPresent(Blocks.STONE, 1, 4, 1);
                    router.assertBuffer(Items.COBBLESTONE, 3);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1600)
    public void extruderMk2TemplateRoundTripAndMimic(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ItemStack module = ModItems.EXTRUDER_MODULE_2.toStack();
        module.set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().facing(RelativeDirection.UP).build());
        me.desht.modularrouters.container.Extruder2ModuleMenu.TemplateHandler template = new me.desht.modularrouters.container.Extruder2ModuleMenu.TemplateHandler(module, null);
        template.setStackInSlot(0, new ItemStack(Items.STONE_BRICKS, 2));
        template.save();
        router.addModule(module);
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.MIMIC_AUGMENT.toStack(), false));
        helper.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK);

        helper.startSequence()
                .thenIdle(router.routerTicks(2) + 5)
                .thenExecute(() -> {
                    helper.assertBlockPresent(ModBlocks.TEMPLATE_FRAME.get(), 1, 2, 1);
                    helper.assertBlockPresent(ModBlocks.TEMPLATE_FRAME.get(), 1, 3, 1);
                    var frame = (me.desht.modularrouters.block.tile.TemplateFrameBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 2, 1)));
                    helper.assertTrue(frame.extendedMimic(), "mimic augment not applied");
                    helper.assertTrue(frame.getCamouflage() != null && frame.getCamouflage().is(Blocks.STONE_BRICKS), "template camouflage mismatch");
                })
                .thenExecute(() -> helper.setBlock(0, 1, 1, Blocks.AIR))
                .thenIdle(router.routerTicks(2) + 5)
                .thenExecute(() -> {
                    helper.assertBlockNotPresent(ModBlocks.TEMPLATE_FRAME.get(), 1, 2, 1);
                    helper.assertBlockNotPresent(ModBlocks.TEMPLATE_FRAME.get(), 1, 3, 1);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void activatorUsesWaterBucketOnCauldron(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.setBlock(1, 2, 1, Blocks.CAULDRON);
        router.addDirectionalModule(ModItems.ACTIVATOR_MODULE, RelativeDirection.UP);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.WATER_BUCKET)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.WATER_CAULDRON, 1, 2, 1);
                    router.assertBuffer(Items.BUCKET, 1);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void activatorMilksCowWithRealEntityInteraction(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, 1, 2, 1);
        ItemStack module = ModItems.ACTIVATOR_MODULE.toStack();
        module.set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().facing(RelativeDirection.UP).build());
        module.set(ModDataComponents.ACTIVATOR_SETTINGS.get(), new me.desht.modularrouters.logic.compiled.CompiledActivatorModule.ActivatorSettings(
                me.desht.modularrouters.logic.compiled.CompiledActivatorModule.ActionType.USE_ITEM_ON_ENTITY,
                me.desht.modularrouters.logic.compiled.CompiledActivatorModule.LookDirection.LEVEL,
                me.desht.modularrouters.logic.compiled.CompiledActivatorModule.EntityMode.NEAREST,
                false));
        router.addModule(module);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.BUCKET)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> router.assertBuffer(Items.MILK_BUCKET, 1))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void flingerDropsExactItemWithConfiguredVelocity(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ItemStack module = ModItems.FLINGER_MODULE.toStack();
        module.set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().facing(RelativeDirection.UP).build());
        module.set(ModDataComponents.FLINGER_SETTINGS.get(), new me.desht.modularrouters.logic.compiled.CompiledFlingerModule.FlingerSettings(0.5f, 0f, 0f));
        router.addModule(module);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.DIAMOND)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    var item = helper.findOneEntity(net.minecraft.world.entity.EntityType.ITEM);
                    helper.assertValueEqual(item.getItem().getCount(), 1, "flinger item count");
                    helper.assertTrue(item.getDeltaMovement().y > 0.4, "flinger vertical velocity not applied");
                    router.assertBufferEmpty();
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void detectorEmitsConfiguredSignalLevel(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ItemStack module = ModItems.DETECTOR_MODULE.toStack();
        module.set(ModDataComponents.DETECTOR_SETTINGS.get(), new me.desht.modularrouters.logic.compiled.CompiledDetectorModule.DetectorSettings(7, false));
        router.addModule(module);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    int max = java.util.Arrays.stream(net.minecraft.core.Direction.values()).mapToInt(d -> router.router().getRedstoneLevel(d, false)).max().orElse(0);
                    helper.assertValueEqual(max, 7, "detector redstone level");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void creativeModuleGeneratesExactConfiguredItems(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addModule(ModItems.CREATIVE_MODULE.toStack());
        router.modifyModule(0, module -> putModuleFilter(module, router.router(), new ItemStack(Items.DIAMOND)));

        helper.startSequence()
                .thenIdle(router.routerTicks(2))
                .thenExecute(() -> router.assertBuffer(Items.DIAMOND, 2))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void playerModuleTransfersToOwnerInventory(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var router = placeRouter(helper, 1, 1, 1);
        ItemStack module = ModItems.PLAYER_MODULE.toStack();
        ((me.desht.modularrouters.item.IPlayerOwned) module.getItem()).setOwner(module, player);
        module.set(ModDataComponents.PLAYER_SETTINGS.get(), new me.desht.modularrouters.logic.compiled.CompiledPlayerModule.PlayerSettings(
                TransferDirection.FROM_ROUTER,
                me.desht.modularrouters.logic.compiled.CompiledPlayerModule.Section.MAIN));
        router.addModule(module);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 2)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(player.getInventory().countItem(Items.APPLE), 1, "player received count");
                    router.assertBuffer(Items.APPLE, 1);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void fluidAdapterTransfersExactlyWholeBucketsInDroplets(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            var storage = net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage.withFixedCapacity(81040, () -> {});
            var handler = new me.desht.modularrouters.porting.fluids.capability.FluidStorageHandler(storage);
            int filled = handler.fill(new me.desht.modularrouters.porting.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1001), me.desht.modularrouters.porting.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            helper.assertValueEqual(filled, 1000, "fractional droplet fill accepted as mB");
            helper.assertValueEqual(storage.getAmount(), 81000L, "filled droplets");
            int second = handler.fill(new me.desht.modularrouters.porting.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1), me.desht.modularrouters.porting.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            helper.assertValueEqual(second, 0, "fractional remainder incorrectly filled");
            helper.assertValueEqual(storage.getAmount(), 81000L, "fractional fill mutated storage");

            try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                storage.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER), 40, tx);
                tx.commit();
            }
            var drained = handler.drain(1000, me.desht.modularrouters.porting.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            helper.assertValueEqual(drained.getAmount(), 1000, "whole-bucket drain amount");
            helper.assertValueEqual(storage.getAmount(), 40L, "fractional droplets lost during drain");
            var none = handler.drain(1, me.desht.modularrouters.porting.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            helper.assertTrue(none.isEmpty(), "sub-mB fluid incorrectly drained");
            helper.assertValueEqual(storage.getAmount(), 40L, "sub-mB drain mutated storage");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void itemAdapterSupportsOversizedSlots(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            ItemStack[] backing = {new ItemStack(Items.APPLE, 80)};
            var storage = new net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage() {
                @Override protected ItemStack getStack() { return backing[0]; }
                @Override protected void setStack(ItemStack stack) { backing[0] = stack; }
                @Override protected int getCapacity(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant variant) { return 128; }
            };
            var handler = new me.desht.modularrouters.porting.items.ItemStorageHandler(storage);
            helper.assertValueEqual(handler.getSlotLimit(0), 128, "oversized slot limit");
            ItemStack extracted = handler.extractItem(0, 80, false);
            helper.assertValueEqual(extracted.getCount(), 80, "oversized extraction count");
            helper.assertTrue(backing[0].isEmpty(), "oversized backing slot not emptied");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void energyUpgradeAndExternalTransactionsRespectRedstoneGate(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addUpgrade(ModItems.ENERGY_UPGRADE.toStack());

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertValueEqual(router.router().getEnergyStorage().getMaxEnergyStored(), 50000, "energy upgrade capacity");
                    var fabricStorage = (team.reborn.energy.api.EnergyStorage) router.router().getEnergyStorage();
                    router.router().setRedstoneBehaviour(RedstoneBehaviour.HIGH);
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        helper.assertValueEqual(fabricStorage.insert(100, tx), 0L, "ungated external energy insertion");
                        tx.commit();
                    }
                    router.router().setRedstoneBehaviour(RedstoneBehaviour.LOW);
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        helper.assertValueEqual(fabricStorage.insert(100, tx), 100L, "gated external energy insertion");
                        tx.commit();
                    }
                    helper.assertValueEqual(router.router().getEnergyStorage().getEnergyStored(), 100, "external energy commit amount");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void fluidUpgradeRaisesExactTransferRate(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addUpgrade(ModItems.FLUID_UPGRADE.toStack(2));

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> helper.assertValueEqual(router.router().getFluidTransferRate(), 70, "fluid transfer rate with two upgrades"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void redstoneAugmentHighModeGatesTransfer(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyModuleSettings(0, settings -> settings.redstone(RedstoneBehaviour.HIGH));
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.REDSTONE_AUGMENT.toStack(), false));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 2)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 0, "unpowered high-mode transfer"))
                .thenExecute(() -> helper.setBlock(0, 1, 1, Blocks.REDSTONE_BLOCK))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "powered high-mode transfer count"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void fastPickupAugmentIgnoresPickupDelay(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.VACUUM_MODULE, RelativeDirection.UP);
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.FAST_PICKUP_AUGMENT.toStack(), false));
        var item = helper.spawnItem(Items.DIAMOND, 1, 2, 1);
        item.setPickUpDelay(10000);

        helper.startSequence()
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> router.assertBuffer(Items.DIAMOND, 1))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void filterRoundRobinAugmentCyclesExactFilterEntries(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyModuleSettings(0, builder -> builder.flags(new ModuleFlags(true, true, false, false, false)));
        router.modifyModule(0, module -> {
            me.desht.modularrouters.container.handler.BaseModuleHandler.ModuleFilterHandler handler = new me.desht.modularrouters.container.handler.BaseModuleHandler.ModuleFilterHandler(module, router.router());
            handler.setStackInSlot(0, new ItemStack(Items.APPLE));
            handler.setStackInSlot(1, new ItemStack(Items.DIAMOND));
            handler.save();
        });
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.FILTER_ROUND_ROBIN_AUGMENT.toStack(), false));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "round-robin first match");
                    router.insertBuffer(new ItemStack(Items.DIAMOND));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.DIAMOND), 1, "round-robin second match");
                    router.insertBuffer(new ItemStack(Items.DIAMOND));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.DIAMOND), 1, "round-robin did not cycle back to apple");
                    router.assertBuffer(Items.DIAMOND, 1);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void xpVacuumAugmentConvertsExactExperience(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addModule(ModItems.VACUUM_MODULE.toStack());
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.XP_VACUUM_AUGMENT.toStack(), false));

        helper.startSequence()
                .thenExecute(() -> {
                    BlockPos abs = helper.absolutePos(new BlockPos(1, 2, 1));
                    helper.getLevel().addFreshEntity(new net.minecraft.world.entity.ExperienceOrb(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.5, abs.getZ() + 0.5, 8));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> router.assertBuffer(Items.EXPERIENCE_BOTTLE, 1))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void stackAugmentTransfersExactDoubleAmount(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.STACK_AUGMENT.toStack(), false));

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE, 4)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.APPLE), 2, "stack augment transfer count");
                    router.assertBuffer(Items.APPLE, 2);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1400)
    public void rangeUpAugmentExtendsSenderRange(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 3, 1, 1);
        router.addTargetedModule(ModItems.SENDER_MODULE_2, 3, 1, 1, Direction.UP);

        helper.startSequence()
                .thenExecute(() -> {
                    var installed = router.router().getModules().getStackInSlot(0);
                    var unmodified = ((me.desht.modularrouters.item.module.ModuleItem) installed.getItem()).compile(router.router(), installed);
                    helper.assertValueEqual(unmodified.getRange(), 24, "sender mk2 base range");
                    router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.RANGE_DOWN_AUGMENT.toStack(23), false));
                    router.insertBuffer(new ItemStack(Items.APPLE, 1));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.APPLE), 0, "target in reduced range without range-up");
                    router.modifyAugments(0, handler -> handler.insertItem(1, ModItems.RANGE_UP_AUGMENT.toStack(), false));
                })
                .thenIdle(router.routerTicks(2))
                .thenExecute(() -> {
                    var installed = router.router().getModules().getStackInSlot(0);
                    var counter = new me.desht.modularrouters.item.augment.AugmentItem.AugmentCounter(installed);
                    var compiled = ((me.desht.modularrouters.item.module.ModuleItem) installed.getItem()).compile(router.router(), installed);
                    helper.assertValueEqual(counter.getAugmentCount(ModItems.RANGE_DOWN_AUGMENT), 23, "range-down augment count");
                    helper.assertValueEqual(counter.getAugmentCount(ModItems.RANGE_UP_AUGMENT), 1, "range-up augment count");
                    helper.assertValueEqual(compiled.getRange(), 2, "sender mk2 augmented range");
                    helper.assertTrue(compiled.getTarget() != null, "range-up target not compiled");
                    helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "range-up target transfer count");
                    router.assertBufferEmpty();
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void regexFilterMatchesExactItemIdPattern(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ChestBlockEntity chest = placeChest(helper, 1, 2, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        router.modifyModuleSettings(0, builder -> builder.flags(new ModuleFlags(true, true, false, false, false)));
        router.modifyModule(0, module -> {
            ItemStack regex = ModItems.REGEX_FILTER.toStack();
            me.desht.modularrouters.item.smartfilter.RegexFilter.setRegexList(regex, List.of("^app"));
            putModuleFilter(module, router.router(), regex);
        });

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.DIAMOND)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(chest.countItem(Items.DIAMOND), 0, "regex non-match transferred");
                    router.clearBuffer();
                    router.insertBuffer(new ItemStack(Items.APPLE));
                })
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertValueEqual(chest.countItem(Items.APPLE), 1, "regex match blocked"))
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void fluidModuleMk2PoursAtRemoteTarget(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        ItemStack module = ModItems.FLUID_MODULE_2.toStack();
        module.set(ModDataComponents.MODULE_TARGET_LIST.get(), new me.desht.modularrouters.logic.ModuleTargetList(List.of(router.target(4, 1, 1, Direction.UP))));
        module.set(ModDataComponents.FLUID_SETTINGS.get(), new FluidModuleSettings(1000, TransferDirection.FROM_ROUTER, false, false));
        router.addModule(module);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.WATER_BUCKET)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.WATER, 4, 1, 1);
                    router.assertBuffer(Items.BUCKET, 1);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void pushingAugmentPushesEntityWithAugmentedVelocity(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        net.minecraft.world.item.ItemStack module = router.addDirectionalModule(ModItems.EXTRUDER_MODULE_1, RelativeDirection.FRONT);
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.PUSHING_AUGMENT.toStack(), false));
        var chicken = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.CHICKEN, 1, 1, 0);

        helper.startSequence()
                .thenExecute(() -> {
                    net.minecraft.world.item.ItemStack installedModule = router.router().getModules().getStackInSlot(0).copy();
                    helper.assertValueEqual(installedModule.getOrDefault(ModDataComponents.AUGMENTS.get(), net.minecraft.world.item.component.ItemContainerContents.EMPTY)
                            .stream().filter(stack -> stack.is(ModItems.PUSHING_AUGMENT.get())).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum(), 1, "pushing augment count");
                    try {
                        var compiled = new me.desht.modularrouters.logic.compiled.CompiledExtruderModule1(router.router(), installedModule);
                        var method = me.desht.modularrouters.logic.compiled.CompiledExtruderModule1.class.getDeclaredMethod(
                                "tryPushEntities", net.minecraft.world.level.Level.class, BlockPos.class, Direction.class);
                        method.setAccessible(true);
                        method.invoke(compiled, helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 0)), Direction.NORTH);
                    } catch (ReflectiveOperationException e) {
                        throw new RuntimeException(e);
                    }
                    helper.assertTrue(chicken.getDeltaMovement().z() < -0.69 && chicken.getDeltaMovement().z() > -0.71,
                            "augmented push velocity: " + chicken.getDeltaMovement());
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void routerSettingsPacketRejectsUnauthorizedPlayer(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        GameProfile trustedProfile = new GameProfile(UUID.randomUUID(), "trusted");
        ItemStack security = ModItems.SECURITY_UPGRADE.toStack();
        security.set(ModDataComponents.SECURITY_LIST.get(), new SecurityList(List.of(new ResolvableProfile(trustedProfile))));
        router.addUpgrade(security);

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    router.router().setRedstoneBehaviour(RedstoneBehaviour.LOW);
                    var stranger = net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "stranger"));
                    me.desht.modularrouters.network.messages.RouterSettingsMessage.handleData(
                            new me.desht.modularrouters.network.messages.RouterSettingsMessage(false, RedstoneBehaviour.HIGH, ModularRouterBlockEntity.EnergyDirection.NONE, router.router().getBlockPos()),
                            me.desht.modularrouters.porting.network.handling.IPayloadContext.of(stranger));
                    helper.assertValueEqual(router.router().getRedstoneBehaviour(), RedstoneBehaviour.LOW, "unauthorized router settings accepted");
                    var trusted = net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel(), trustedProfile);
                    trusted.moveTo(router.router().getBlockPos().getX() + 0.5, router.router().getBlockPos().getY() + 1.0,
                            router.router().getBlockPos().getZ() + 0.5, 0.0f, 0.0f);
                    me.desht.modularrouters.network.messages.RouterSettingsMessage.handleData(
                            new me.desht.modularrouters.network.messages.RouterSettingsMessage(false, RedstoneBehaviour.HIGH, ModularRouterBlockEntity.EnergyDirection.NONE, router.router().getBlockPos()),
                            me.desht.modularrouters.porting.network.handling.IPayloadContext.of(trusted));
                    helper.assertValueEqual(router.router().getRedstoneBehaviour(), RedstoneBehaviour.HIGH, "authorized router settings rejected");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void bulkFilterPacketRejectsForgedTargetButAcceptsModuleTarget(GameTestHelper helper) {
        ChestBlockEntity legitimateChest = placeChest(helper, 1, 2, 1);
        legitimateChest.setItem(0, new ItemStack(Items.APPLE, 3));
        ChestBlockEntity forgedChest = placeChest(helper, 2, 2, 1);
        forgedChest.setItem(0, new ItemStack(Items.DIAMOND, 3));
        var router = placeRouter(helper, 1, 1, 1);
        router.addTargetedModule(ModItems.SENDER_MODULE_2, 1, 2, 1, Direction.UP);
        ItemStack installedModule = router.router().getModules().getStackInSlot(0);
        putModuleFilter(installedModule, router.router(), ModItems.BULK_ITEM_FILTER.toStack());

        helper.startSequence().thenExecute(() -> {
            var player = net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "bulk-filter-tester"));
            player.moveTo(router.router().getBlockPos().getX() + 0.5, router.router().getBlockPos().getY() + 1.0,
                    router.router().getBlockPos().getZ() + 0.5, 0.0f, 0.0f);
            var context = me.desht.modularrouters.porting.network.handling.IPayloadContext.of(player);
            var locator = me.desht.modularrouters.util.MFLocator.filterInInstalledModule(router.router().getBlockPos(), 0, 0);
            player.containerMenu = new me.desht.modularrouters.container.BulkItemFilterMenu(1, player.getInventory(), locator);

            var forgedTarget = new me.desht.modularrouters.logic.ModuleTarget(helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 1)), Direction.UP);
            me.desht.modularrouters.network.messages.BulkFilterUpdateMessage.handleData(
                    me.desht.modularrouters.network.messages.BulkFilterUpdateMessage.targeted(
                            me.desht.modularrouters.network.messages.BulkFilterUpdateMessage.FilterOp.LOAD, locator, forgedTarget), context);
            ItemStack filterAfterForgery = new ModuleFilterHandler(router.router().getModules().getStackInSlot(0), router.router()).getStackInSlot(0);
            helper.assertTrue(new BulkFilterHandler(filterAfterForgery, null).getStackInSlot(0).isEmpty(), "forged bulk-filter target loaded items");

            var legitimateTarget = new me.desht.modularrouters.logic.ModuleTarget(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 1)), Direction.UP);
            me.desht.modularrouters.network.messages.BulkFilterUpdateMessage.handleData(
                    me.desht.modularrouters.network.messages.BulkFilterUpdateMessage.targeted(
                            me.desht.modularrouters.network.messages.BulkFilterUpdateMessage.FilterOp.LOAD, locator, legitimateTarget), context);
            ItemStack filterAfterLegitimate = new ModuleFilterHandler(router.router().getModules().getStackInSlot(0), router.router()).getStackInSlot(0);
            helper.assertValueEqual(new BulkFilterHandler(filterAfterLegitimate, null).getStackInSlot(0).getItem(), Items.APPLE,
                    "legitimate module target rejected");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void networkPacketsRejectInvalidOpenGuiAndMalformedModulePatch(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        helper.startSequence().thenExecute(() -> {
            var player = net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "packet-tester"));
            var context = me.desht.modularrouters.porting.network.handling.IPayloadContext.of(player);

            me.desht.modularrouters.network.messages.OpenGuiMessage.handleData(
                    me.desht.modularrouters.network.messages.OpenGuiMessage.openModuleInHand(
                            me.desht.modularrouters.util.MFLocator.heldModule(net.minecraft.world.InteractionHand.MAIN_HAND)), context);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "invalid empty-hand module GUI opened");

            ItemStack module = ModItems.SENDER_MODULE_1.toStack();
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, module);
            var locator = me.desht.modularrouters.util.MFLocator.heldModule(net.minecraft.world.InteractionHand.MAIN_HAND);
            player.containerMenu = new me.desht.modularrouters.container.ModuleMenu(
                    me.desht.modularrouters.core.ModMenuTypes.BASE_MODULE_MENU.get(), 1, player.getInventory(), locator);

            var badPatch = net.minecraft.core.component.DataComponentPatch.builder()
                    .set(ModDataComponents.AUGMENTS.get(), net.minecraft.world.item.component.ItemContainerContents.fromItems(
                            java.util.List.of(ModItems.STACK_AUGMENT.toStack())))
                    .build();
            me.desht.modularrouters.network.messages.ModuleSettingsMessage.handleData(
                    new me.desht.modularrouters.network.messages.ModuleSettingsMessage(locator, badPatch), context);
            helper.assertValueEqual(module.getOrDefault(ModDataComponents.AUGMENTS.get(), net.minecraft.world.item.component.ItemContainerContents.EMPTY)
                    .stream().filter(stack -> !stack.isEmpty()).count(), 0L, "malformed augment patch applied");

            var goodPatch = net.minecraft.core.component.DataComponentPatch.builder()
                    .set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().redstone(RedstoneBehaviour.HIGH).build())
                    .build();
            me.desht.modularrouters.network.messages.ModuleSettingsMessage.handleData(
                    new me.desht.modularrouters.network.messages.ModuleSettingsMessage(locator, goodPatch), context);
            helper.assertValueEqual(module.getOrDefault(ModDataComponents.COMMON_MODULE_SETTINGS.get(), me.desht.modularrouters.logic.settings.ModuleSettings.DEFAULT)
                    .redstoneBehaviour(), RedstoneBehaviour.HIGH, "legitimate module settings patch rejected");

            BlockPos routerPos = router.router().getBlockPos();
            var badFilterLocator = me.desht.modularrouters.util.MFLocator.filterInInstalledModule(routerPos, 0, 99);
            var badModuleLocator = me.desht.modularrouters.util.MFLocator.filterInInstalledModule(routerPos, 99, 0);
            helper.assertTrue(badFilterLocator.getTargetItem(player).isEmpty(), "out-of-range filter slot resolved");
            helper.assertTrue(badModuleLocator.getModuleStack(player).isEmpty(), "out-of-range router module slot resolved");
            me.desht.modularrouters.network.messages.OpenGuiMessage.handleData(
                    me.desht.modularrouters.network.messages.OpenGuiMessage.openFilterInInstalledModule(badFilterLocator), context);
            me.desht.modularrouters.network.messages.OpenGuiMessage.handleData(
                    me.desht.modularrouters.network.messages.OpenGuiMessage.openFilterInInstalledModule(badModuleLocator), context);

            BlockPos unloadedRouterPos = new BlockPos(1_000_000, 100, 1_000_000);
            var unloadedLocator = me.desht.modularrouters.util.MFLocator.moduleInRouter(unloadedRouterPos, 0);
            helper.assertTrue(unloadedLocator.getRouter(helper.getLevel()).isEmpty(), "unloaded router locator resolved");
            helper.assertTrue(!helper.getLevel().getChunkSource().hasChunk(unloadedRouterPos.getX() >> 4, unloadedRouterPos.getZ() >> 4),
                    "router locator chunk-loaded network-supplied position");

            player.containerMenu = player.inventoryMenu;
            player.moveTo(routerPos.getX() + 100.5, routerPos.getY() + 1.0, routerPos.getZ() + 0.5, 0.0f, 0.0f);
            me.desht.modularrouters.network.messages.OpenGuiMessage.handleData(
                    me.desht.modularrouters.network.messages.OpenGuiMessage.openRouter(
                            me.desht.modularrouters.util.MFLocator.moduleInRouter(routerPos, 0)), context);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "remote router GUI opened beyond interaction range");
        }).thenSucceed();
    }


    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void vacuumRegulatorDoesNotDuplicateWhenBufferExceedsLimit(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.VACUUM_MODULE, RelativeDirection.UP);
        router.modifyModuleSettings(0, settings -> settings.regulated(1));
        router.modifyAugments(0, handler -> handler.insertItem(0, ModItems.REGULATOR_AUGMENT.toStack(), false));
        router.insertBuffer(new ItemStack(Items.APPLE, 32));
        var ground = helper.spawnItem(Items.APPLE, 1.5f, 2.5f, 1.5f);
        ground.getItem().setCount(64);

        helper.startSequence()
                .thenIdle(router.routerTicks(2))
                .thenExecute(() -> {
                    helper.assertTrue(ground.isAlive(), "ground item was consumed by overfilled regulated vacuum");
                    helper.assertValueEqual(ground.getItem().getCount(), 64, "ground item count changed");
                    router.assertBuffer(Items.APPLE, 32);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void routerBufferStorageSimulationHasNoCommitSideEffects(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.startSequence().thenExecute(() -> {
            var storage = router.router().getBufferStorage();
            long version = router.router().getBuffer() instanceof me.desht.modularrouters.container.handler.BufferHandler buffer
                    ? buffer.getContentsVersion() : -1;
            var apple = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.APPLE);
            try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                helper.assertValueEqual(storage.insert(apple, 10, tx), 10L, "simulated insertion amount");
            }
            helper.assertTrue(router.router().getBufferItemStack().isEmpty(), "aborted insertion mutated buffer");
            long afterAbort = ((me.desht.modularrouters.container.handler.BufferHandler) router.router().getBuffer()).getContentsVersion();
            helper.assertValueEqual(afterAbort, version, "aborted transaction caused contents-change side effects");

            try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                storage.insert(apple, 10, tx);
                tx.commit();
            }
            helper.assertValueEqual(router.router().getBufferItemStack().getCount(), 10, "committed insertion amount");
            long afterCommit = ((me.desht.modularrouters.container.handler.BufferHandler) router.router().getBuffer()).getContentsVersion();
            helper.assertValueEqual(afterCommit, version + 1, "committed insertion did not commit exactly once");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void energyItemInRouterBufferChargesAndDischargesExactly(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.startSequence().thenExecute(() -> {
            team.reborn.energy.api.EnergyStorage.ITEM.registerForItems((stack, context) ->
                    team.reborn.energy.api.base.SimpleEnergyItem.createStorage(context, 1000, 1000, 1000), Items.STICK);
            router.insertBuffer(new ItemStack(Items.STICK));
            var energy = me.desht.modularrouters.porting.capabilities.Capabilities.findItemInHandler(
                    router.router().getBuffer(), 0, me.desht.modularrouters.porting.capabilities.Capabilities.EnergyStorage.ITEM);
            helper.assertTrue(energy != null, "buffer energy item capability missing");
            helper.assertValueEqual(energy.receiveEnergy(600, false), 600, "charge amount");
            helper.assertValueEqual(team.reborn.energy.api.base.SimpleEnergyItem.getStoredEnergyUnchecked(router.router().getBufferItemStack()), 600L, "charge not persisted in buffer stack");
            helper.assertValueEqual(energy.extractEnergy(100, true), 100, "simulated discharge amount");
            helper.assertValueEqual(team.reborn.energy.api.base.SimpleEnergyItem.getStoredEnergyUnchecked(router.router().getBufferItemStack()), 600L, "simulated discharge mutated energy");
            helper.assertValueEqual(energy.extractEnergy(250, false), 250, "discharge amount");
            helper.assertValueEqual(team.reborn.energy.api.base.SimpleEnergyItem.getStoredEnergyUnchecked(router.router().getBufferItemStack()), 350L, "discharge not persisted in buffer stack");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void clientSyncMarkerClearsOnlyCamouflageAndPreservesClientState(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        net.minecraft.world.item.ItemStack camo = ModItems.CAMOUFLAGE_UPGRADE.toStack();
        camo.set(ModDataComponents.CAMOUFLAGE.get(), Blocks.STONE.defaultBlockState());
        router.addUpgrade(camo);
        router.addUpgrade(ModItems.ENERGY_UPGRADE.toStack());
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(router.router().getCamouflage() != null && router.router().getCamouflage().is(Blocks.STONE), "initial camouflage missing");
                    router.router().getUpgrades().extractItem(0, 1, false);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(router.router().getCamouflage() == null, "server camouflage not removed");
                    var syncTag = router.router().getUpdateTag(helper.getLevel().registryAccess());
                    ModularRouterBlockEntity clientCopy = new ModularRouterBlockEntity(router.router().getBlockPos(), router.router().getBlockState());
                    clientCopy.setLevel(helper.getLevel());
                    clientCopy.setCamouflage(Blocks.STONE.defaultBlockState());
                    clientCopy.getBuffer().insertItem(0, new ItemStack(Items.APPLE, 7), false);
                    clientCopy.getModules().insertItem(0, ModItems.SENDER_MODULE_1.toStack(), false);
                    clientCopy.loadAdditional(syncTag, helper.getLevel().registryAccess());
                    helper.assertTrue(clientCopy.getCamouflage() == null, "client sync did not clear removed camouflage");
                    helper.assertValueEqual(clientCopy.getBufferItemStack().getCount(), 7, "client sync wiped buffer contents");
                    helper.assertTrue(clientCopy.getModules().getStackInSlot(0).is(ModItems.SENDER_MODULE_1.get()), "client sync wiped module contents");
                    helper.assertTrue(clientCopy.getEnergyStorage().getMaxEnergyStored() > 0, "client sync lost energy capacity");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void camouflageableBlockEntitiesExposeThreadSafeRenderData(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.setBlock(2, 1, 1, ModBlocks.TEMPLATE_FRAME.get());
        var frame = (me.desht.modularrouters.block.tile.TemplateFrameBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(2, 1, 1)));
        helper.startSequence().thenExecute(() -> {
            router.router().setCamouflage(Blocks.STONE.defaultBlockState());
            frame.setCamouflage(Blocks.GLASS.defaultBlockState());
            helper.assertTrue(router.router().getRenderData() instanceof net.minecraft.world.level.block.state.BlockState state && state.is(Blocks.STONE), "router render data mismatch");
            helper.assertTrue(frame.getRenderData() instanceof net.minecraft.world.level.block.state.BlockState state && state.is(Blocks.GLASS), "template frame render data mismatch");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void nonSlottedStorageRejectsNonzeroSlotAndSimulatesExactly(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            class SlotStorage extends net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage {
                ItemStack stack = ItemStack.EMPTY;
                @Override protected ItemStack getStack() { return stack; }
                @Override protected void setStack(ItemStack stack) { this.stack = stack; }
            }
            var first = new SlotStorage();
            var second = new SlotStorage();
            var multiView = new net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>() {
                @Override public long insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
                    return first.insert(resource, maxAmount, transaction);
                }
                @Override public long extract(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
                    return first.extract(resource, maxAmount, transaction);
                }
                @Override public java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>> iterator() {
                    return java.util.List.<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>>of(first, second).iterator();
                }
            };
            var handler = new me.desht.modularrouters.porting.items.ItemStorageHandler(multiView);
            ItemStack attempted = new ItemStack(Items.APPLE, 5);
            ItemStack rejected = handler.insertItem(1, attempted.copy(), true);
            helper.assertValueEqual(rejected.getCount(), 5, "non-slotted storage accepted slot 1 in simulation");
            helper.assertTrue(first.stack.isEmpty() && second.stack.isEmpty(), "non-slotted simulation mutated a view");
            ItemStack remainder = handler.insertItem(0, attempted.copy(), false);
            helper.assertTrue(remainder.isEmpty(), "slot 0 insertion rejected");
            helper.assertValueEqual(first.stack.getCount(), 5, "slot 0 insertion count");
            helper.assertTrue(second.stack.isEmpty(), "slot 0 insertion leaked into second view");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void nonSlottedStorageExtractsFromSecondView(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            class SlotStorage extends net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage {
                ItemStack stack = ItemStack.EMPTY;
                @Override protected ItemStack getStack() { return stack; }
                @Override protected void setStack(ItemStack stack) { this.stack = stack; }
            }
            var first = new SlotStorage();
            var second = new SlotStorage();
            var multiView = new net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>() {
                @Override public long insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
                    return first.insert(resource, maxAmount, transaction);
                }
                @Override public long extract(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
                    return first.extract(resource, maxAmount, transaction);
                }
                @Override public java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>> iterator() {
                    return java.util.List.<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>>of(first, second).iterator();
                }
            };
            var handler = new me.desht.modularrouters.porting.items.ItemStorageHandler(multiView);
            second.stack = new ItemStack(Items.CARROT, 3);

            ItemStack simulated = handler.extractItem(1, 2, true);
            helper.assertValueEqual(simulated.getCount(), 2, "slot 1 simulation count");
            helper.assertTrue(simulated.is(Items.CARROT), "slot 1 simulation item");
            helper.assertValueEqual(second.stack.getCount(), 3, "slot 1 simulation mutated view");
            ItemStack extracted = handler.extractItem(1, 2, false);
            helper.assertValueEqual(extracted.getCount(), 2, "slot 1 extraction count");
            helper.assertTrue(extracted.is(Items.CARROT), "slot 1 extraction item");
            helper.assertValueEqual(second.stack.getCount(), 1, "slot 1 extraction remainder");
            helper.assertTrue(first.stack.isEmpty(), "slot 1 extraction drained first view");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void filterUpdateRejectsComponentInjectionAndBulkReplacement(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            try {
                var method = me.desht.modularrouters.network.messages.FilterUpdateMessage.class.getDeclaredMethod(
                        "sanitiseFilterUpdate", ItemStack.class, ItemStack.class);
                method.setAccessible(true);
                ItemStack original = ModItems.MOD_FILTER.toStack();
                original.set(ModDataComponents.FILTER_STRINGS.get(), List.of("minecraft"));
                ItemStack malicious = original.copy();
                malicious.set(ModDataComponents.FILTER_STRINGS.get(), List.of("fabric"));
                malicious.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
                malicious.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(new net.minecraft.nbt.CompoundTag()));
                ItemStack sanitised = (ItemStack) method.invoke(null, original, malicious);
                helper.assertTrue(sanitised != null, "legitimate filter update rejected");
                helper.assertValueEqual(sanitised.getOrDefault(ModDataComponents.FILTER_STRINGS.get(), List.of()), List.of("fabric"), "filter strings not updated");
                helper.assertTrue(sanitised.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS,
                        net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).isEmpty(), "enchantments component injected");
                helper.assertFalse(sanitised.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA), "custom data component injected");

                ItemStack bulkOriginal = ModItems.BULK_ITEM_FILTER.toStack();
                ItemStack bulkReplacement = (ItemStack) method.invoke(null, bulkOriginal, bulkOriginal.copy());
                helper.assertTrue(bulkReplacement == null, "bulk filter replacement accepted");
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void moduleSettingsPacketClampsNumericRanges(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            var player = net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "settings-tester"));
            var context = me.desht.modularrouters.porting.network.handling.IPayloadContext.of(player);
            ItemStack module = ModItems.SENDER_MODULE_1.toStack();
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, module);
            var locator = me.desht.modularrouters.util.MFLocator.heldModule(net.minecraft.world.InteractionHand.MAIN_HAND);
            player.containerMenu = new me.desht.modularrouters.container.ModuleMenu(
                    me.desht.modularrouters.core.ModMenuTypes.BASE_MODULE_MENU.get(), 1, player.getInventory(), locator);

            var patch = net.minecraft.core.component.DataComponentPatch.builder()
                    .set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().regulated(999).build())
                    .set(ModDataComponents.DETECTOR_SETTINGS.get(), new me.desht.modularrouters.logic.compiled.CompiledDetectorModule.DetectorSettings(99, true))
                    .set(ModDataComponents.FLINGER_SETTINGS.get(), new me.desht.modularrouters.logic.compiled.CompiledFlingerModule.FlingerSettings(Float.NaN, 999.0f, -999.0f))
                    .set(ModDataComponents.FLUID_SETTINGS.get(), new me.desht.modularrouters.logic.compiled.CompiledFluidModule.FluidModuleSettings(Integer.MAX_VALUE, TransferDirection.TO_ROUTER, true, true))
                    .build();
            me.desht.modularrouters.network.messages.ModuleSettingsMessage.handleData(
                    new me.desht.modularrouters.network.messages.ModuleSettingsMessage(locator, patch), context);

            helper.assertValueEqual(me.desht.modularrouters.item.module.ModuleItem.getCommonSettings(module).regulatorAmount(), 64, "regulator not clamped");
            helper.assertValueEqual(module.get(ModDataComponents.DETECTOR_SETTINGS.get()).signalLevel(), 15, "detector signal not clamped");
            var flinger = module.get(ModDataComponents.FLINGER_SETTINGS.get());
            helper.assertValueEqual(flinger.speed(), 0.0f, "non-finite flinger speed not clamped");
            helper.assertValueEqual(flinger.pitch(), 90.0f, "flinger pitch not clamped");
            helper.assertValueEqual(flinger.yaw(), -60.0f, "flinger yaw not clamped");
            int maxFluid = me.desht.modularrouters.config.ConfigHolder.common.router.baseTickRate.get()
                    * me.desht.modularrouters.config.ConfigHolder.common.router.fluidMaxTransferRate.get();
            helper.assertValueEqual(module.get(ModDataComponents.FLUID_SETTINGS.get()).maxTransfer(), maxFluid, "fluid max transfer not clamped");

            ItemStack fluidModule = ModItems.FLUID_MODULE.toStack();
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, fluidModule);
            var fluidPercentPatch = net.minecraft.core.component.DataComponentPatch.builder()
                    .set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().regulated(999).build())
                    .set(ModDataComponents.FLUID_SETTINGS.get(), new me.desht.modularrouters.logic.compiled.CompiledFluidModule.FluidModuleSettings(0, TransferDirection.TO_ROUTER, false, false))
                    .build();
            me.desht.modularrouters.network.messages.ModuleSettingsMessage.handleData(
                    new me.desht.modularrouters.network.messages.ModuleSettingsMessage(locator, fluidPercentPatch), context);
            helper.assertValueEqual(me.desht.modularrouters.item.module.ModuleItem.getCommonSettings(fluidModule).regulatorAmount(), 100, "fluid percent regulator not clamped");

            var fluidAbsolutePatch = net.minecraft.core.component.DataComponentPatch.builder()
                    .set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().regulated(1500).build())
                    .set(ModDataComponents.FLUID_SETTINGS.get(), new me.desht.modularrouters.logic.compiled.CompiledFluidModule.FluidModuleSettings(0, TransferDirection.TO_ROUTER, false, true))
                    .build();
            me.desht.modularrouters.network.messages.ModuleSettingsMessage.handleData(
                    new me.desht.modularrouters.network.messages.ModuleSettingsMessage(locator, fluidAbsolutePatch), context);
            helper.assertValueEqual(me.desht.modularrouters.item.module.ModuleItem.getCommonSettings(fluidModule).regulatorAmount(), 1500, "fluid absolute regulator was incorrectly clamped");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void heldLocatorShapeAndSecurityMenuAccessAreRejected(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        GameProfile trustedProfile = new GameProfile(UUID.randomUUID(), "trusted");
        ItemStack security = ModItems.SECURITY_UPGRADE.toStack();
        security.set(ModDataComponents.SECURITY_LIST.get(), new SecurityList(List.of(new ResolvableProfile(trustedProfile))));
        router.addUpgrade(security);

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    var player = net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "shape-tester"));
                    var context = me.desht.modularrouters.porting.network.handling.IPayloadContext.of(player);
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ModItems.SENDER_MODULE_1.toStack());
                    player.moveTo(router.router().getBlockPos().getX() + 0.5, router.router().getBlockPos().getY() + 1.0,
                            router.router().getBlockPos().getZ() + 0.5, 0.0f, 0.0f);
                    var malformed = new me.desht.modularrouters.util.MFLocator(net.minecraft.world.InteractionHand.MAIN_HAND,
                            router.router().getBlockPos(), 0, -1, me.desht.modularrouters.util.MFLocator.ItemType.MODULE);
                    me.desht.modularrouters.network.messages.OpenGuiMessage.handleData(
                            me.desht.modularrouters.network.messages.OpenGuiMessage.openModuleInHand(malformed), context);
                    helper.assertTrue(player.containerMenu == player.inventoryMenu, "malformed held-module locator opened a GUI");

                    var installedLocator = me.desht.modularrouters.util.MFLocator.moduleInRouter(router.router().getBlockPos(), 0);
                    var menu = new me.desht.modularrouters.container.ModuleMenu(
                            me.desht.modularrouters.core.ModMenuTypes.BASE_MODULE_MENU.get(), 2, player.getInventory(), installedLocator);
                    helper.assertFalse(menu.stillValid(player), "security-protected module menu remained valid for stranger");
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void moduleSettingsPacketRejectsRemoteRouterAccess(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    var player = net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "remote-settings-tester"));
                    var context = me.desht.modularrouters.porting.network.handling.IPayloadContext.of(player);
                    var locator = me.desht.modularrouters.util.MFLocator.moduleInRouter(router.router().getBlockPos(), 0);
                    player.containerMenu = new me.desht.modularrouters.container.ModuleMenu(
                            me.desht.modularrouters.core.ModMenuTypes.BASE_MODULE_MENU.get(), 1, player.getInventory(), locator);
                    player.moveTo(router.router().getBlockPos().getX() + 100.5, router.router().getBlockPos().getY() + 1.0,
                            router.router().getBlockPos().getZ() + 0.5, 0.0f, 0.0f);
                    var patch = net.minecraft.core.component.DataComponentPatch.builder()
                            .set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().redstone(RedstoneBehaviour.HIGH).build())
                            .build();
                    me.desht.modularrouters.network.messages.ModuleSettingsMessage.handleData(
                            new me.desht.modularrouters.network.messages.ModuleSettingsMessage(locator, patch), context);
                    ItemStack installed = router.router().getModules().getStackInSlot(0);
                    helper.assertValueEqual(me.desht.modularrouters.item.module.ModuleItem.getCommonSettings(installed).redstoneBehaviour(),
                            RedstoneBehaviour.ALWAYS, "remote module settings patch applied");
                })
                .thenSucceed();
    }


    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void heldModuleMenuRejectsMovingHostingModuleAndInvalidatesMovedStack(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            var player = helper.makeMockServerPlayerInLevel();
            ItemStack module = ModItems.SENDER_MODULE_1.toStack();
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, module);
            var locator = me.desht.modularrouters.util.MFLocator.heldModule(net.minecraft.world.InteractionHand.MAIN_HAND);
            var menu = new me.desht.modularrouters.container.ModuleMenu(
                    me.desht.modularrouters.core.ModMenuTypes.BASE_MODULE_MENU.get(), 1, player.getInventory(), locator);
            helper.assertTrue(menu.stillValid(player), "valid held module menu rejected");

            int hostedSlot = -1;
            for (int i = 0; i < menu.slots.size(); i++) {
                if (menu.slots.get(i).getItem() == module) {
                    hostedSlot = i;
                    break;
                }
            }
            final int slot = hostedSlot;
            helper.assertTrue(slot >= 0, "hosting module slot not found in menu");
            for (net.minecraft.world.inventory.ClickType type : new net.minecraft.world.inventory.ClickType[]{
                    net.minecraft.world.inventory.ClickType.PICKUP,
                    net.minecraft.world.inventory.ClickType.THROW,
                    net.minecraft.world.inventory.ClickType.QUICK_MOVE,
                    net.minecraft.world.inventory.ClickType.SWAP,
                    net.minecraft.world.inventory.ClickType.CLONE}) {
                menu.clicked(slot, 0, type, player);
            }
            menu.clicked(slot, 40, net.minecraft.world.inventory.ClickType.SWAP, player);
            helper.assertTrue(player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND) == module,
                    "hosting module moved by container click");

            module.setCount(2);
            helper.assertFalse(menu.stillValid(player), "stacked hosting module remained valid");
            module.setCount(1);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.assertFalse(menu.stillValid(player), "moved hosting module remained valid");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void heldModuleMenuRejectsSwapFromOtherSlotForMainHandAndOffHand(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            // Case 1: main-hand host module swapped out by hovering another slot and pressing its hotbar key
            var player = helper.makeMockServerPlayerInLevel();
            player.getInventory().selected = 2;
            ItemStack mainHandModule = ModItems.SENDER_MODULE_1.toStack();
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, mainHandModule);
            ItemStack diamond = new ItemStack(Items.DIAMOND);
            player.getInventory().setItem(9, diamond);
            var mainLocator = me.desht.modularrouters.util.MFLocator.heldModule(net.minecraft.world.InteractionHand.MAIN_HAND);
            var mainMenu = new me.desht.modularrouters.container.ModuleMenu(
                    me.desht.modularrouters.core.ModMenuTypes.BASE_MODULE_MENU.get(), 1, player.getInventory(), mainLocator);
            int otherSlotMain = -1;
            for (int i = 0; i < mainMenu.slots.size(); i++) {
                if (mainMenu.slots.get(i).getItem() == diamond) {
                    otherSlotMain = i;
                    break;
                }
            }
            helper.assertTrue(otherSlotMain >= 0, "other inventory slot not found for main-hand swap test");
            mainMenu.clicked(otherSlotMain, 2, net.minecraft.world.inventory.ClickType.SWAP, player);
            helper.assertTrue(player.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND) == mainHandModule,
                    "main-hand hosting module was swapped out via hotbar key from another slot");
            helper.assertTrue(mainMenu.slots.get(otherSlotMain).getItem() == diamond,
                    "other slot item changed despite blocked main-hand SWAP");
            helper.assertTrue(mainMenu.stillValid(player), "main-hand module menu invalidated after blocked SWAP");

            // Case 2: off-hand host module swapped out by hovering another slot and pressing offhand key (40)
            var offhandPlayer = helper.makeMockServerPlayerInLevel();
            ItemStack offHandModule = ModItems.PULLER_MODULE_1.toStack();
            offhandPlayer.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, offHandModule);
            ItemStack emerald = new ItemStack(Items.EMERALD);
            offhandPlayer.getInventory().setItem(9, emerald);
            var offLocator = me.desht.modularrouters.util.MFLocator.heldModule(net.minecraft.world.InteractionHand.OFF_HAND);
            var offMenu = new me.desht.modularrouters.container.ModuleMenu(
                    me.desht.modularrouters.core.ModMenuTypes.BASE_MODULE_MENU.get(), 2, offhandPlayer.getInventory(), offLocator);
            int otherSlotOff = -1;
            for (int i = 0; i < offMenu.slots.size(); i++) {
                if (offMenu.slots.get(i).getItem() == emerald) {
                    otherSlotOff = i;
                    break;
                }
            }
            helper.assertTrue(otherSlotOff >= 0, "other inventory slot not found for off-hand swap test");
            offMenu.clicked(otherSlotOff, 40, net.minecraft.world.inventory.ClickType.SWAP, offhandPlayer);
            helper.assertTrue(offhandPlayer.getItemInHand(net.minecraft.world.InteractionHand.OFF_HAND) == offHandModule,
                    "off-hand hosting module was swapped out via offhand key from another slot");
            helper.assertTrue(offMenu.slots.get(otherSlotOff).getItem() == emerald,
                    "other slot item changed despite blocked off-hand SWAP");
            helper.assertTrue(offMenu.stillValid(offhandPlayer), "off-hand module menu invalidated after blocked SWAP");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void fluidTransferDoesNotCreatePartialBucketFromItemContainer(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            class BucketOnlyTank extends me.desht.modularrouters.porting.fluids.capability.templates.FluidTank {
                BucketOnlyTank(int capacity) {
                    super(capacity);
                }

                @Override
                public me.desht.modularrouters.porting.fluids.FluidStack drain(
                        me.desht.modularrouters.porting.fluids.FluidStack resource, FluidAction action) {
                    return resource.getAmount() < 1000 ? me.desht.modularrouters.porting.fluids.FluidStack.EMPTY.copy() : super.drain(resource, action);
                }
            }
            BucketOnlyTank source = new BucketOnlyTank(1000);
            source.setFluid(new me.desht.modularrouters.porting.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000));
            var destination = new me.desht.modularrouters.porting.fluids.capability.templates.FluidTank(1000);
            destination.setFluid(new me.desht.modularrouters.porting.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 500));

            var transferred = me.desht.modularrouters.porting.fluids.FluidUtil.tryFluidTransfer(destination, source, 1000, true);
            helper.assertTrue(transferred.isEmpty(), "partial bucket transfer incorrectly succeeded");
            helper.assertValueEqual(source.getFluidAmount(), 1000, "source lost fluid in rejected partial transfer");
            helper.assertValueEqual(destination.getFluidAmount(), 500, "destination gained fluid in rejected partial transfer");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void routerFluidStorageReusesBufferSlotWithinTransaction(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.startSequence().thenExecute(() -> {
            router.insertBuffer(new ItemStack(Items.WATER_BUCKET));
            var storage = new me.desht.modularrouters.util.transfer.RouterFluidStorage(router.router());
            var water = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER);
            try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                long first = storage.extract(water, 81000, tx);
                long second = storage.extract(water, 81000, tx);
                helper.assertValueEqual(first, 81000L, "first transactional bucket extraction");
                helper.assertValueEqual(second, 0L, "same bucket extracted twice in one transaction");
            }
            helper.assertTrue(router.getBuffer().is(Items.WATER_BUCKET), "aborted transaction changed buffer bucket");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void pureStorageViewExtractsWithoutStorageInterface(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            class PureView extends net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant<Long>
                    implements net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant> {
                private net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.CARROT);
                private long amount = 3;

                @Override
                public long extract(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource, long maxAmount,
                                    net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
                    if (!this.resource.equals(resource)) return 0;
                    updateSnapshots(transaction);
                    long extracted = Math.min(amount, maxAmount);
                    amount -= extracted;
                    if (amount == 0) this.resource = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.blank();
                    return extracted;
                }

                @Override protected Long createSnapshot() { return amount; }
                @Override protected void readSnapshot(Long snapshot) {
                    amount = snapshot;
                    if (amount > 0) resource = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.CARROT);
                }

                @Override public boolean isResourceBlank() { return resource.isBlank(); }
                @Override public net.fabricmc.fabric.api.transfer.v1.item.ItemVariant getResource() { return resource; }
                @Override public long getAmount() { return amount; }
                @Override public long getCapacity() { return 64; }
            }
            PureView view = new PureView();
            var storage = new net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>() {
                @Override public long insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource, long maxAmount,
                                             net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) { return 0; }
                @Override public long extract(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant resource, long maxAmount,
                                              net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) { return 0; }
                @Override public java.util.Iterator<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>> iterator() {
                    return java.util.List.<net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>>of(view).iterator();
                }
            };
            var handler = new me.desht.modularrouters.porting.items.ItemStorageHandler(storage);
            ItemStack simulated = handler.extractItem(0, 2, true);
            helper.assertValueEqual(simulated.getCount(), 2, "pure StorageView simulation count");
            helper.assertValueEqual(view.getAmount(), 3L, "pure StorageView simulation mutated amount");
            ItemStack extracted = handler.extractItem(0, 2, false);
            helper.assertValueEqual(extracted.getCount(), 2, "pure StorageView extraction count");
            helper.assertValueEqual(view.getAmount(), 1L, "pure StorageView extraction remainder");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void pickupDelayAugmentRecipeAcceptsSlimeBallTag(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            var holder = helper.getLevel().getRecipeManager()
                    .byKey(net.minecraft.resources.ResourceLocation.parse("modularrouters:pickup_delay_augment"))
                    .orElseThrow(() -> new IllegalStateException("pickup delay recipe missing"));
            helper.assertTrue(holder.value() instanceof net.minecraft.world.item.crafting.ShapelessRecipe,
                    "pickup delay recipe is not shapeless");
            boolean acceptsSlimeBall = holder.value().getIngredients().stream()
                    .anyMatch(ingredient -> ingredient.test(new ItemStack(Items.SLIME_BALL)));
            helper.assertTrue(acceptsSlimeBall, "pickup delay recipe does not accept c:slime_balls slime balls");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void pickaxeModuleRecipeDoesNotMutateCraftingInput(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            ItemStack input = new ItemStack(Items.DIAMOND_PICKAXE, 1);
            ItemStack module = ModItems.BREAKER_MODULE.toStack();
            ((me.desht.modularrouters.item.module.IPickaxeUser) module.getItem()).setPickaxe(module, input);
            helper.assertTrue(input.get(net.minecraft.core.component.DataComponents.UNBREAKABLE) == null,
                    "crafting input pickaxe was mutated to unbreakable");
            ItemStack stored = ((me.desht.modularrouters.item.module.IPickaxeUser) module.getItem()).getPickaxe(module);
            helper.assertTrue(stored.get(net.minecraft.core.component.DataComponents.UNBREAKABLE) != null,
                    "module pickaxe copy is not unbreakable");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void installedSmartFilterUpdateMarksRouterForRecompile(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        helper.startSequence()
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    var player = helper.makeMockServerPlayerInLevel();
                    var locator = me.desht.modularrouters.util.MFLocator.filterInInstalledModule(router.router().getBlockPos(), 0, 0);
                    locator.setFilterStack(player, ModItems.MOD_FILTER.toStack());
                    try {
                        var field = me.desht.modularrouters.block.tile.ModularRouterBlockEntity.class.getDeclaredField("recompileNeeded");
                        field.setAccessible(true);
                        java.util.EnumSet<?> flags = (java.util.EnumSet<?>) field.get(router.router());
                        helper.assertTrue(flags.contains(me.desht.modularrouters.block.tile.ModularRouterBlockEntity.RecompileFlag.MODULES),
                                "installed smart filter update did not request module recompilation");
                    } catch (ReflectiveOperationException e) {
                        throw new RuntimeException(e);
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void fluidModuleFailedPourDoesNotDrainBucket(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        helper.setBlock(1, 1, 0, Blocks.STONE);
        net.minecraft.world.item.ItemStack module = ModItems.FLUID_MODULE.toStack();
        module.set(ModDataComponents.FLUID_SETTINGS.get(), new FluidModuleSettings(0, TransferDirection.FROM_ROUTER, true, false));
        module.set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().facing(RelativeDirection.FRONT).build());
        router.addModule(module);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.WATER_BUCKET)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> {
                    helper.assertTrue(router.getBuffer().is(Items.WATER_BUCKET), "failed pour drained the water bucket");
                    helper.assertBlockPresent(Blocks.STONE, 1, 1, 0);
                })
                .thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void playerModuleResetReturnsAugmentsWhenPlayerOwned(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            var player = helper.makeMockServerPlayerInLevel();
            ItemStack inputModule = ModItems.PLAYER_MODULE.toStack();
            var augments = new me.desht.modularrouters.container.handler.AugmentHandler(inputModule, null);
            augments.insertItem(0, ModItems.REGULATOR_AUGMENT.toStack(), false);
            ItemStack crafted = ModItems.PLAYER_MODULE.toStack();
            var craftingGrid = new net.minecraft.world.SimpleContainer(inputModule);

            int before = player.getInventory().items.stream()
                    .filter(stack -> stack.is(ModItems.REGULATOR_AUGMENT.get())).mapToInt(ItemStack::getCount).sum();
            me.desht.modularrouters.event.MiscEventHandler.onItemCrafted(player, crafted, craftingGrid);
            int after = player.getInventory().items.stream()
                    .filter(stack -> stack.is(ModItems.REGULATOR_AUGMENT.get())).mapToInt(ItemStack::getCount).sum();
            helper.assertValueEqual(after - before, 1, "player-owned module reset did not return augment");
            helper.assertTrue(((me.desht.modularrouters.item.IPlayerOwned) crafted.getItem()).getOwnerProfile(crafted).isPresent(),
                    "player-owned module reset did not preserve owner tagging");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void itemStackHandlerDeserializeClearsStaleSlots(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            var handler = new me.desht.modularrouters.porting.items.ItemStackHandler(2);
            handler.setStackInSlot(0, new ItemStack(Items.APPLE));
            var donor = new me.desht.modularrouters.porting.items.ItemStackHandler(2);
            donor.setStackInSlot(1, new ItemStack(Items.CARROT));
            var tag = donor.serializeNBT(helper.getLevel().registryAccess());
            handler.deserializeNBT(helper.getLevel().registryAccess(), tag);
            helper.assertTrue(handler.getStackInSlot(0).isEmpty(), "stale slot survived deserializeNBT");
            helper.assertTrue(handler.getStackInSlot(1).is(Items.CARROT), "serialized slot missing after deserializeNBT");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void removingRouterUnregistersCompiledPlayerModuleListeners(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        java.util.UUID ownerId = java.util.UUID.randomUUID();
        ItemStack module = ModItems.PLAYER_MODULE.toStack();
        module.set(ModDataComponents.OWNER.get(), new net.minecraft.world.item.component.ResolvableProfile(
                new GameProfile(ownerId, "listener-owner")));
        router.addModule(module);

        helper.startSequence()
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertFalse(playerModuleListenerOwners(ownerId).isEmpty(), "compiled player module listener missing"))
                .thenExecute(() -> helper.setBlock(1, 1, 1, Blocks.AIR))
                .thenIdle(2)
                .thenExecute(() -> helper.assertValueEqual(playerModuleListenerOwners(ownerId).size(), 0,
                        "removed router leaked player module listeners"))
                .thenSucceed();
    }

    private static java.util.List<Object> playerModuleListenerOwners(java.util.UUID playerId) {
        try {
            var listenersField = me.desht.modularrouters.porting.bus.SimpleEventBus.class.getDeclaredField("listeners");
            listenersField.setAccessible(true);
            java.util.List<?> listeners = (java.util.List<?>) listenersField.get(me.desht.modularrouters.porting.common.NeoForge.EVENT_BUS);
            java.util.List<Object> owners = new java.util.ArrayList<>();
            for (Object listener : listeners) {
                var ownerField = listener.getClass().getDeclaredField("owner");
                ownerField.setAccessible(true);
                if (ownerField.get(listener) instanceof me.desht.modularrouters.logic.compiled.CompiledPlayerModule owner
                        && playerId.equals(owner.getPlayerId()) && !owners.contains(owner)) {
                    owners.add(owner);
                }
            }
            return owners;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void filledBucketUsesFluidBucketItemForNonWaterFluids(GameTestHelper helper) {
        helper.startSequence().thenExecute(() -> {
            ItemStack bucket = me.desht.modularrouters.porting.fluids.FluidUtil.getFilledBucket(
                    new me.desht.modularrouters.porting.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1000));
            helper.assertTrue(bucket.is(Items.LAVA_BUCKET), "lava fluid did not use its own bucket item");
        }).thenSucceed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void schedulerExecutesMultipleSameTickTasksWithoutOverwrite(GameTestHelper helper) {
        java.util.concurrent.atomic.AtomicInteger aRuns = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger bRuns = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger cRuns = new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger dRuns = new java.util.concurrent.atomic.AtomicInteger();

        class RepeatingTask implements me.desht.modularrouters.util.Scheduler.Task {
            private final java.util.concurrent.atomic.AtomicInteger counter;
            private final int maxRuns;
            private final Runnable onFirstRun;
            private int runs;

            RepeatingTask(java.util.concurrent.atomic.AtomicInteger counter, int maxRuns, Runnable onFirstRun) {
                this.counter = counter;
                this.maxRuns = maxRuns;
                this.onFirstRun = onFirstRun;
            }

            @Override
            public boolean execute() {
                counter.incrementAndGet();
                runs++;
                if (runs == 2 && onFirstRun != null) onFirstRun.run();
                return runs < maxRuns;
            }
        }

        helper.startSequence()
                .thenExecute(() -> {
                    me.desht.modularrouters.util.Scheduler.server().execute(new RepeatingTask(aRuns, 2, null));
                    me.desht.modularrouters.util.Scheduler.server().execute(new RepeatingTask(bRuns, 3, () -> {
                        me.desht.modularrouters.util.Scheduler.server().execute(new RepeatingTask(cRuns, 2, null));
                        me.desht.modularrouters.util.Scheduler.server().execute(new RepeatingTask(dRuns, 2, null));
                    }));
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertValueEqual(aRuns.get(), 2, "first compacted scheduler task count");
                    helper.assertValueEqual(bRuns.get(), 3, "second compacted scheduler task count");
                    helper.assertValueEqual(cRuns.get(), 2, "first nested scheduler task was overwritten or lost");
                    helper.assertValueEqual(dRuns.get(), 2, "second nested scheduler task was overwritten or lost");
                })
                .thenSucceed();
    }


    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 1000)
    public void fluidModuleDoesNotDrainBucketIntoPartiallyFilledTank(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        router.addDirectionalModule(ModItems.FLUID_MODULE, RelativeDirection.UP);
        helper.startSequence().thenExecute(() -> {
            router.insertBuffer(new ItemStack(Items.WATER_BUCKET));
            var routerHandler = router.router().getFluidHandler();
            helper.assertTrue(routerHandler != null, "router bucket fluid handler missing");
            var destination = new me.desht.modularrouters.porting.fluids.capability.templates.FluidTank(1000);
            destination.setFluid(new me.desht.modularrouters.porting.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 500));
            var compiled = new me.desht.modularrouters.logic.compiled.CompiledFluidModule(router.router(), ModItems.FLUID_MODULE.toStack());
            try {
                var method = me.desht.modularrouters.logic.compiled.CompiledFluidModule.class.getDeclaredMethod(
                        "doTransfer", me.desht.modularrouters.block.tile.ModularRouterBlockEntity.class,
                        me.desht.modularrouters.porting.fluids.capability.IFluidHandler.class,
                        me.desht.modularrouters.porting.fluids.capability.IFluidHandler.class,
                        TransferDirection.class);
                method.setAccessible(true);
                boolean moved = (boolean) method.invoke(compiled, router.router(), routerHandler, destination, TransferDirection.FROM_ROUTER);
                helper.assertFalse(moved, "fluid module moved a partial bucket into tank");
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
            helper.assertValueEqual(destination.getFluidAmount(), 500, "destination gained a partial bucket");
            helper.assertTrue(router.getBuffer().is(Items.WATER_BUCKET), "source bucket was drained by rejected partial transfer");
        }).thenSucceed();
    }


}
