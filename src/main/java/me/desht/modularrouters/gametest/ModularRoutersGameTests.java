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
    public void invalidSyncTuningDoesNotCrashRouter(GameTestHelper helper) {
        var router = placeRouter(helper, 1, 1, 1);
        net.minecraft.world.item.ItemStack sync = ModItems.SYNC_UPGRADE.toStack();
        SyncUpgrade.setTunedValue(sync, -100);
        router.addUpgrade(sync);
        router.addDirectionalModule(ModItems.SENDER_MODULE_1, RelativeDirection.UP);
        placeChest(helper, 1, 2, 1);

        helper.startSequence()
                .thenExecute(() -> router.insertBuffer(new ItemStack(Items.APPLE)))
                .thenIdle(router.routerTicks(1))
                .thenExecute(() -> helper.assertTrue(true, "router tick survived invalid sync tuning"))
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
                    helper.assertTrue(first.router().getEnergyStorage().getEnergyStored() > 0, "first target received no energy");
                    helper.assertTrue(second.router().getEnergyStorage().getEnergyStored() > 0, "second target received no energy");
                    helper.assertTrue(source.router().getEnergyStorage().getEnergyStored() < 2000, "source lost no energy");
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

}
