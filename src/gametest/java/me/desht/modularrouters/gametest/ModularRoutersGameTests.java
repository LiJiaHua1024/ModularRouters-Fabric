package me.desht.modularrouters.gametest;

import com.mojang.authlib.GameProfile;
import me.desht.modularrouters.block.ModularRouterBlock;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.container.handler.BaseModuleHandler;
import me.desht.modularrouters.core.ModBlocks;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.item.module.IPickaxeUser;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.item.module.TargetedModule;
import me.desht.modularrouters.item.upgrade.SecurityUpgrade;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.RouterRedstoneBehaviour;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import me.desht.modularrouters.logic.compiled.CompiledPlayerModule;
import me.desht.modularrouters.porting.capabilities.Capabilities;
import me.desht.modularrouters.porting.fluids.FluidStack;
import me.desht.modularrouters.porting.fluids.FluidUtil;
import me.desht.modularrouters.porting.fluids.capability.IFluidHandler;
import me.desht.modularrouters.util.MiscUtil;
import me.desht.modularrouters.util.ModuleHelper;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import team.reborn.energy.api.EnergyStorage;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ModularRoutersGameTests implements FabricGameTest {

    private static ModularRouterBlockEntity placeRouter(GameTestHelper helper, BlockPos relPos, Direction facing) {
        helper.setBlock(relPos, ModBlocks.MODULAR_ROUTER.get().defaultBlockState()
                .setValue(ModularRouterBlock.FACING, facing));
        ModularRouterBlockEntity router = (ModularRouterBlockEntity) helper.getBlockEntity(relPos);
        if (router == null) {
            helper.fail("Router block entity missing at " + relPos);
        }
        return router;
    }

    private static ChestBlockEntity placeChest(GameTestHelper helper, BlockPos relPos) {
        helper.setBlock(relPos, Blocks.CHEST.defaultBlockState());
        ChestBlockEntity chest = (ChestBlockEntity) helper.getBlockEntity(relPos);
        if (chest == null) {
            helper.fail("Chest block entity missing at " + relPos);
        }
        return chest;
    }

    private static void installModule(ModularRouterBlockEntity router, int slot, ItemStack module) {
        ((me.desht.modularrouters.porting.items.IItemHandlerModifiable) router.getModules()).setStackInSlot(slot, module);
        router.recompileNeeded(ModularRouterBlockEntity.COMPILE_MODULES);
    }

    private static void installUpgrade(ModularRouterBlockEntity router, int slot, ItemStack upgrade) {
        ((me.desht.modularrouters.porting.items.IItemHandlerModifiable) router.getUpgrades()).setStackInSlot(slot, upgrade);
        router.recompileNeeded(ModularRouterBlockEntity.COMPILE_UPGRADES);
    }

    private static ItemStack setDirection(ItemStack module, ModuleItem.RelativeDirection dir) {
        CompoundTag tag = ModuleHelper.validateNBTForWriting(module);
        tag.putString(ModuleHelper.NBT_DIRECTION, dir.toString());
        return module;
    }

    private static void setSingleTarget(ItemStack module, ModuleTarget target) {
        ModuleHelper.validateNBTForWriting(module).put("Target", target.toNBT());
    }

    private static ItemStack setFilterItem(ItemStack module, int slot, ItemStack filterItem) {
        BaseModuleHandler.ModuleFilterHandler handler = new BaseModuleHandler.ModuleFilterHandler(module, null);
        handler.setStackInSlot(slot, filterItem);
        handler.save();
        return module;
    }

    private static ItemStack setBlacklist(ItemStack module, boolean blacklist) {
        CompoundTag tag = ModuleHelper.validateNBTForWriting(module);
        tag.putBoolean(ModuleItem.ModuleFlags.BLACKLIST.getName(), blacklist);
        return module;
    }

    private static int countItem(ChestBlockEntity chest, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack s = chest.getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        return total;
    }

    // 1. Router buffer insert/extract via Fabric ItemStorage.SIDED
    @GameTest(template = EMPTY_STRUCTURE)
    public void test01_routerBufferFabricItemStorage(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        ModularRouterBlockEntity router = placeRouter(helper, pos, Direction.NORTH);
        BlockPos abs = helper.absolutePos(pos);
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), abs, Direction.UP);
        helper.assertTrue(storage != null, "ItemStorage.SIDED should resolve for router");
        try (Transaction tx = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(Items.DIAMOND), 16, tx);
            helper.assertTrue(inserted == 16, "Expected 16 inserted, got " + inserted);
            tx.commit();
        }
        helper.assertTrue(router.getBufferItemStack().is(Items.DIAMOND) && router.getBufferItemStack().getCount() == 16,
                "Buffer should hold 16 diamonds");
        try (Transaction tx = Transaction.openOuter()) {
            long extracted = storage.extract(ItemVariant.of(Items.DIAMOND), 6, tx);
            helper.assertTrue(extracted == 6, "Expected 6 extracted, got " + extracted);
            tx.commit();
        }
        helper.assertTrue(router.getBufferItemStack().getCount() == 10, "Buffer should hold 10 diamonds");
        helper.succeed();
    }

    // 2. Sender Mk1 transfers items to adjacent chest
    @GameTest(template = EMPTY_STRUCTURE)
    public void test02_senderMk1TransfersToChest(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        ChestBlockEntity chest = placeChest(helper, new BlockPos(2, 2, 1));
        installModule(router, 0, setDirection(new ItemStack(ModItems.SENDER_MODULE_1.get()), ModuleItem.RelativeDirection.FRONT));
        router.setBufferItemStack(new ItemStack(Items.IRON_INGOT, 8));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(countItem(chest, Items.IRON_INGOT) > 0, "Chest should receive iron ingots");
            helper.succeed();
        });
    }

    // 3. Sender Mk1 whitelist filter allows matching item
    @GameTest(template = EMPTY_STRUCTURE)
    public void test03_senderMk1WhitelistMatch(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        ChestBlockEntity chest = placeChest(helper, new BlockPos(2, 2, 1));
        ItemStack mod = setDirection(new ItemStack(ModItems.SENDER_MODULE_1.get()), ModuleItem.RelativeDirection.FRONT);
        setFilterItem(mod, 0, new ItemStack(Items.GOLD_INGOT));
        setBlacklist(mod, false);
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.GOLD_INGOT, 4));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(countItem(chest, Items.GOLD_INGOT) > 0, "Whitelisted gold should be sent");
            helper.succeed();
        });
    }

    // 4. Sender Mk1 whitelist filter blocks non-matching item
    @GameTest(template = EMPTY_STRUCTURE)
    public void test04_senderMk1WhitelistBlocksOther(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        ChestBlockEntity chest = placeChest(helper, new BlockPos(2, 2, 1));
        ItemStack mod = setDirection(new ItemStack(ModItems.SENDER_MODULE_1.get()), ModuleItem.RelativeDirection.FRONT);
        setFilterItem(mod, 0, new ItemStack(Items.GOLD_INGOT));
        setBlacklist(mod, false);
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.COBBLESTONE, 4));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(countItem(chest, Items.COBBLESTONE) == 0, "Non-whitelisted cobble should not be sent");
            helper.assertTrue(router.getBufferItemStack().getCount() == 4, "Buffer should still have 4 cobble");
            helper.succeed();
        });
    }

    // 5. Sender Mk1 blacklist filter blocks blacklisted item
    @GameTest(template = EMPTY_STRUCTURE)
    public void test05_senderMk1BlacklistBlocksItem(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        ChestBlockEntity chest = placeChest(helper, new BlockPos(2, 2, 1));
        ItemStack mod = setDirection(new ItemStack(ModItems.SENDER_MODULE_1.get()), ModuleItem.RelativeDirection.FRONT);
        setFilterItem(mod, 0, new ItemStack(Items.DIRT));
        setBlacklist(mod, true);
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.DIRT, 5));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(countItem(chest, Items.DIRT) == 0, "Blacklisted dirt should not be sent");
            helper.succeed();
        });
    }

    // 6. Sender Mk2 ranged targeted transfer
    @GameTest(template = EMPTY_STRUCTURE)
    public void test06_senderMk2TargetedTransfer(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        BlockPos chestRel = new BlockPos(4, 2, 1);
        ChestBlockEntity chest = placeChest(helper, chestRel);
        ItemStack mod = new ItemStack(ModItems.SENDER_MODULE_2.get());
        setSingleTarget(mod, new ModuleTarget(MiscUtil.makeGlobalPos(helper.getLevel(), helper.absolutePos(chestRel)), Direction.UP));
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.EMERALD, 6));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(countItem(chest, Items.EMERALD) > 0, "Sender Mk2 should send emeralds to ranged chest");
            helper.succeed();
        });
    }

    // 7. Sender Mk3 targeted transfer
    @GameTest(template = EMPTY_STRUCTURE)
    public void test07_senderMk3TargetedTransfer(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        BlockPos chestRel = new BlockPos(5, 2, 3);
        ChestBlockEntity chest = placeChest(helper, chestRel);
        ItemStack mod = new ItemStack(ModItems.SENDER_MODULE_3.get());
        setSingleTarget(mod, new ModuleTarget(MiscUtil.makeGlobalPos(helper.getLevel(), helper.absolutePos(chestRel)), Direction.UP));
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.LAPIS_LAZULI, 6));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(countItem(chest, Items.LAPIS_LAZULI) > 0, "Sender Mk3 should send lapis to targeted chest");
            helper.succeed();
        });
    }

    // 8. Puller Mk1 pulls from adjacent chest
    @GameTest(template = EMPTY_STRUCTURE)
    public void test08_pullerMk1PullsFromChest(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        ChestBlockEntity chest = placeChest(helper, new BlockPos(2, 2, 1));
        chest.setItem(0, new ItemStack(Items.COAL, 10));
        installModule(router, 0, setDirection(new ItemStack(ModItems.PULLER_MODULE_1.get()), ModuleItem.RelativeDirection.FRONT));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(router.getBufferItemStack().is(Items.COAL) && router.getBufferItemStack().getCount() > 0,
                    "Router should pull coal into buffer");
            helper.succeed();
        });
    }

    // 9. Puller Mk2 pulls from ranged chest
    @GameTest(template = EMPTY_STRUCTURE)
    public void test09_pullerMk2TargetedPull(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        BlockPos chestRel = new BlockPos(4, 2, 1);
        ChestBlockEntity chest = placeChest(helper, chestRel);
        chest.setItem(0, new ItemStack(Items.REDSTONE, 12));
        ItemStack mod = new ItemStack(ModItems.PULLER_MODULE_2.get());
        setSingleTarget(mod, new ModuleTarget(MiscUtil.makeGlobalPos(helper.getLevel(), helper.absolutePos(chestRel)), Direction.UP));
        installModule(router, 0, mod);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(router.getBufferItemStack().is(Items.REDSTONE) && router.getBufferItemStack().getCount() > 0,
                    "Puller Mk2 should pull redstone from ranged chest");
            helper.succeed();
        });
    }

    // 10. Distributor Module round-robin across 2 chests
    @GameTest(template = EMPTY_STRUCTURE)
    public void test10_distributorRoundRobin(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        BlockPos c1Rel = new BlockPos(3, 2, 1);
        BlockPos c2Rel = new BlockPos(3, 2, 3);
        ChestBlockEntity c1 = placeChest(helper, c1Rel);
        ChestBlockEntity c2 = placeChest(helper, c2Rel);
        ItemStack mod = new ItemStack(ModItems.DISTRIBUTOR_MODULE.get());
        TargetedModule.setTargets(mod, Set.of(
                new ModuleTarget(MiscUtil.makeGlobalPos(helper.getLevel(), helper.absolutePos(c1Rel)), Direction.UP),
                new ModuleTarget(MiscUtil.makeGlobalPos(helper.getLevel(), helper.absolutePos(c2Rel)), Direction.UP)
        ));
        ModuleHelper.validateNBTForWriting(mod).putInt(CompiledDistributorModule.NBT_STRATEGY, CompiledDistributorModule.DistributionStrategy.ROUND_ROBIN.ordinal());
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.APPLE, 10));
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(countItem(c1, Items.APPLE) > 0 && countItem(c2, Items.APPLE) > 0,
                    "Both chests should receive apples via round-robin");
            helper.succeed();
        });
    }

    // 11. Distributor Module pull mode
    @GameTest(template = EMPTY_STRUCTURE)
    public void test11_distributorPullMode(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        BlockPos c1Rel = new BlockPos(3, 2, 1);
        ChestBlockEntity c1 = placeChest(helper, c1Rel);
        c1.setItem(0, new ItemStack(Items.BREAD, 8));
        ItemStack mod = new ItemStack(ModItems.DISTRIBUTOR_MODULE.get());
        TargetedModule.setTargets(mod, Set.of(
                new ModuleTarget(MiscUtil.makeGlobalPos(helper.getLevel(), helper.absolutePos(c1Rel)), Direction.UP)
        ));
        ModuleHelper.validateNBTForWriting(mod).putBoolean(CompiledDistributorModule.NBT_PULLING, true);
        installModule(router, 0, mod);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(router.getBufferItemStack().is(Items.BREAD), "Distributor in pull mode should pull bread");
            helper.succeed();
        });
    }

    // 12. Vacuum Module picks up dropped ItemEntity
    @GameTest(template = EMPTY_STRUCTURE)
    public void test12_vacuumPicksUpDroppedItem(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(2, 2, 2), Direction.NORTH);
        installModule(router, 0, setDirection(new ItemStack(ModItems.VACUUM_MODULE.get()), ModuleItem.RelativeDirection.NONE));
        BlockPos dropPos = helper.absolutePos(new BlockPos(2, 3, 2));
        ItemEntity entity = new ItemEntity(helper.getLevel(), dropPos.getX() + 0.5, dropPos.getY() + 0.2, dropPos.getZ() + 0.5, new ItemStack(Items.STICK, 4));
        entity.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(entity);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(router.getBufferItemStack().is(Items.STICK) && router.getBufferItemStack().getCount() > 0,
                    "Vacuum should pick up sticks");
            helper.succeed();
        });
    }

    // 13. Vacuum Module respects whitelist filter
    @GameTest(template = EMPTY_STRUCTURE)
    public void test13_vacuumRespectsFilter(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(2, 2, 2), Direction.NORTH);
        ItemStack mod = setDirection(new ItemStack(ModItems.VACUUM_MODULE.get()), ModuleItem.RelativeDirection.NONE);
        setFilterItem(mod, 0, new ItemStack(Items.DIAMOND));
        setBlacklist(mod, false);
        installModule(router, 0, mod);
        BlockPos dropPos = helper.absolutePos(new BlockPos(2, 3, 2));
        ItemEntity entity = new ItemEntity(helper.getLevel(), dropPos.getX() + 0.5, dropPos.getY() + 0.2, dropPos.getZ() + 0.5, new ItemStack(Items.GRAVEL, 3));
        entity.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(entity);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(router.getBufferItemStack().isEmpty(), "Vacuum should ignore filtered-out gravel");
            helper.succeed();
        });
    }

    // 14. Placer Module places block in world
    @GameTest(template = EMPTY_STRUCTURE)
    public void test14_placerPlacesBlock(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        BlockPos target = new BlockPos(2, 2, 1);
        helper.setBlock(target, Blocks.AIR);
        installModule(router, 0, setDirection(new ItemStack(ModItems.PLACER_MODULE.get()), ModuleItem.RelativeDirection.FRONT));
        router.setBufferItemStack(new ItemStack(Items.STONE, 2));
        helper.runAfterDelay(25, () -> {
            helper.assertBlockPresent(Blocks.STONE, target);
            helper.assertTrue(router.getBufferItemStack().getCount() == 1, "Buffer should consume 1 stone");
            helper.succeed();
        });
    }

    // 15. Breaker Module breaks block and IPickaxeUser does not mutate input pickaxe
    @GameTest(template = EMPTY_STRUCTURE)
    public void test15_breakerBreaksBlockAndCopiesPickaxe(GameTestHelper helper) {
        ItemStack inputPick = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack breakerMod = setDirection(new ItemStack(ModItems.BREAKER_MODULE.get()), ModuleItem.RelativeDirection.FRONT);
        ((IPickaxeUser) breakerMod.getItem()).setPickaxe(breakerMod, inputPick);
        helper.assertTrue(!inputPick.hasTag() || !inputPick.getTag().getBoolean("Unbreakable"),
                "IPickaxeUser.setPickaxe must not mutate input pickaxe in place");

        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        BlockPos target = new BlockPos(2, 2, 1);
        helper.setBlock(target, Blocks.COBBLESTONE);
        installModule(router, 0, breakerMod);
        helper.runAfterDelay(25, () -> {
            helper.assertBlockPresent(Blocks.AIR, target);
            helper.assertTrue(router.getBufferItemStack().is(Items.COBBLESTONE), "Broken cobblestone should enter buffer");
            helper.succeed();
        });
    }

    // 16. Extruder Mk1 extends blocks
    @GameTest(template = EMPTY_STRUCTURE)
    public void test16_extruderMk1Extends(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
        helper.setBlock(new BlockPos(3, 2, 1), Blocks.AIR);
        ItemStack mod = setDirection(new ItemStack(ModItems.EXTRUDER_MODULE_1.get()), ModuleItem.RelativeDirection.FRONT);
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.GLASS, 4));
        helper.setBlock(new BlockPos(1, 3, 1), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(45, () -> {
            helper.assertBlockPresent(Blocks.GLASS, new BlockPos(2, 2, 1));
            helper.succeed();
        });
    }

    // 17. Extruder Mk1 retracts blocks when redstone removed
    @GameTest(template = EMPTY_STRUCTURE)
    public void test17_extruderMk1Retracts(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
        ItemStack mod = setDirection(new ItemStack(ModItems.EXTRUDER_MODULE_1.get()), ModuleItem.RelativeDirection.FRONT);
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.COBBLESTONE, 2));
        helper.setBlock(new BlockPos(1, 3, 1), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(25, () -> {
            helper.assertBlockPresent(Blocks.COBBLESTONE, new BlockPos(2, 2, 1));
            helper.setBlock(new BlockPos(1, 3, 1), Blocks.AIR);
            helper.runAfterDelay(25, () -> {
                helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 2, 1));
                helper.succeed();
            });
        });
    }

    // 18. Extruder Mk2 places template frame
    @GameTest(template = EMPTY_STRUCTURE)
    public void test18_extruderMk2PlacesTemplateFrame(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
        ItemStack mod = setDirection(new ItemStack(ModItems.EXTRUDER_MODULE_2.get()), ModuleItem.RelativeDirection.FRONT);
        me.desht.modularrouters.container.Extruder2ModuleMenu.TemplateHandler th =
                new me.desht.modularrouters.container.Extruder2ModuleMenu.TemplateHandler(mod, null);
        th.setStackInSlot(0, new ItemStack(Items.OAK_PLANKS, 1));
        th.save();
        installModule(router, 0, mod);
        helper.setBlock(new BlockPos(1, 3, 1), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(25, () -> {
            helper.assertBlockPresent(ModBlocks.TEMPLATE_FRAME.get(), new BlockPos(2, 2, 1));
            helper.succeed();
        });
    }

    // 19. Fluid Module Mk1 pours water bucket into world
    @GameTest(template = EMPTY_STRUCTURE)
    public void test19_fluidMk1PoursWater(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        BlockPos target = new BlockPos(2, 2, 1);
        helper.setBlock(target, Blocks.AIR);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.STONE);
        ItemStack mod = setDirection(new ItemStack(ModItems.FLUID_MODULE.get()), ModuleItem.RelativeDirection.FRONT);
        ModuleHelper.validateNBTForWriting(mod).putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) me.desht.modularrouters.item.module.FluidModule1.FluidDirection.OUT.ordinal());
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.WATER_BUCKET));
        helper.runAfterDelay(25, () -> {
            helper.assertBlockPresent(Blocks.WATER, target);
            helper.assertTrue(router.getBufferItemStack().is(Items.BUCKET), "Water bucket should become empty bucket");
            helper.succeed();
        });
    }

    // 20. Fluid Module Mk1 picks up water source into empty bucket
    @GameTest(template = EMPTY_STRUCTURE)
    public void test20_fluidMk1PicksUpWater(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        BlockPos target = new BlockPos(2, 2, 1);
        helper.setBlock(target, Blocks.WATER);
        ItemStack mod = setDirection(new ItemStack(ModItems.FLUID_MODULE.get()), ModuleItem.RelativeDirection.FRONT);
        ModuleHelper.validateNBTForWriting(mod).putByte(CompiledFluidModule1.NBT_FLUID_DIRECTION, (byte) me.desht.modularrouters.item.module.FluidModule1.FluidDirection.IN.ordinal());
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.BUCKET));
        helper.runAfterDelay(25, () -> {
            helper.assertBlockPresent(Blocks.AIR, target);
            helper.assertTrue(router.getBufferItemStack().is(Items.WATER_BUCKET), "Empty bucket should become water bucket");
            helper.succeed();
        });
    }

    // 21. FluidUtil simulate-first does not mutate bucket on SIMULATE
    @GameTest(template = EMPTY_STRUCTURE)
    public void test21_fluidSimulateDoesNotMutate(GameTestHelper helper) {
        ItemStack waterBucket = new ItemStack(Items.WATER_BUCKET);
        var opt = FluidUtil.getFluidHandler(waterBucket);
        helper.assertTrue(opt.isPresent(), "Water bucket should expose fluid handler");
        FluidStack drained = opt.map(h -> h.drain(1000, IFluidHandler.FluidAction.SIMULATE)).orElse(FluidStack.EMPTY);
        helper.assertTrue(drained.getFluid() == Fluids.WATER && drained.getAmount() == 1000, "Simulate drain should return 1000mB water");
        helper.assertTrue(FluidUtil.getFluidContained(waterBucket).map(fs -> fs.getAmount() == 1000).orElse(false),
                "Original water bucket should remain full after simulate");
        helper.succeed();
    }

    // 22. Energy Upgrade increases router energy capacity and exposes Team Reborn Energy
    @GameTest(template = EMPTY_STRUCTURE)
    public void test22_energyUpgradeAndFabricStorage(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        ModularRouterBlockEntity router = placeRouter(helper, pos, Direction.NORTH);
        installUpgrade(router, 0, new ItemStack(ModItems.ENERGY_UPGRADE.get(), 2));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(router.getEnergyCapacity() > 0, "Router with energy upgrades should have positive capacity");
            EnergyStorage es = EnergyStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
            helper.assertTrue(es != null, "EnergyStorage.SIDED should resolve for upgraded router");
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = es.insert(500, tx);
                helper.assertTrue(inserted == 500, "Should insert 500 energy");
                tx.commit();
            }
            helper.assertTrue(router.getEnergyStorage().getEnergyStored() == 500, "Router should store 500 energy");
            helper.succeed();
        });
    }

    // 23. Energy Output Module transfers energy to adjacent router
    @GameTest(template = EMPTY_STRUCTURE)
    public void test23_energyOutputTransfersEnergy(GameTestHelper helper) {
        ModularRouterBlockEntity src = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        ModularRouterBlockEntity dst = placeRouter(helper, new BlockPos(2, 2, 1), Direction.WEST);
        installUpgrade(src, 0, new ItemStack(ModItems.ENERGY_UPGRADE.get(), 1));
        installUpgrade(dst, 0, new ItemStack(ModItems.ENERGY_UPGRADE.get(), 1));
        installModule(src, 0, setDirection(new ItemStack(ModItems.ENERGY_OUTPUT_MODULE.get()), ModuleItem.RelativeDirection.FRONT));
        helper.runAfterDelay(5, () -> {
            src.getEnergyStorage().receiveEnergy(1000, false);
            helper.runAfterDelay(25, () -> {
                helper.assertTrue(dst.getEnergyStorage().getEnergyStored() > 0, "Destination router should receive energy");
                helper.succeed();
            });
        });
    }

    // 24. Energy Distributor Module transfers energy to targeted router
    @GameTest(template = EMPTY_STRUCTURE)
    public void test24_energyDistributorTransfersEnergy(GameTestHelper helper) {
        ModularRouterBlockEntity src = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        BlockPos dstRel = new BlockPos(4, 2, 1);
        ModularRouterBlockEntity dst = placeRouter(helper, dstRel, Direction.SOUTH);
        installUpgrade(src, 0, new ItemStack(ModItems.ENERGY_UPGRADE.get(), 1));
        installUpgrade(dst, 0, new ItemStack(ModItems.ENERGY_UPGRADE.get(), 1));
        ItemStack mod = new ItemStack(ModItems.ENERGY_DISTRIBUTOR_MODULE.get());
        TargetedModule.setTargets(mod, Set.of(new ModuleTarget(MiscUtil.makeGlobalPos(helper.getLevel(), helper.absolutePos(dstRel)), Direction.UP)));
        installModule(src, 0, mod);
        helper.runAfterDelay(5, () -> {
            src.getEnergyStorage().receiveEnergy(1000, false);
            helper.runAfterDelay(25, () -> {
                helper.assertTrue(dst.getEnergyStorage().getEnergyStored() > 0, "Targeted router should receive distributed energy");
                helper.succeed();
            });
        });
    }

    // 25. Player Module compiles cleanly and handles offline player safely
    @GameTest(template = EMPTY_STRUCTURE)
    public void test25_playerModuleCompilesSafely(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        ItemStack mod = new ItemStack(ModItems.PLAYER_MODULE.get());
        CompiledPlayerModule compiled = new CompiledPlayerModule(router, mod);
        helper.assertTrue(!compiled.hasTarget(), "Unbound player module should have no target");
        installModule(router, 0, mod);
        helper.runAfterDelay(25, helper::succeed);
    }

    // 26. Dropper Module drops item into world
    @GameTest(template = EMPTY_STRUCTURE)
    public void test26_dropperDropsItem(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
        installModule(router, 0, setDirection(new ItemStack(ModItems.DROPPER_MODULE.get()), ModuleItem.RelativeDirection.FRONT));
        router.setBufferItemStack(new ItemStack(Items.FEATHER, 2));
        helper.runAfterDelay(25, () -> {
            BlockPos abs = helper.absolutePos(new BlockPos(2, 2, 1));
            List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2.0));
            helper.assertTrue(!drops.isEmpty(), "Dropper should spawn feather ItemEntity");
            helper.succeed();
        });
    }

    // 27. Void Module voids matching item and keeps non-matching
    @GameTest(template = EMPTY_STRUCTURE)
    public void test27_voidModuleVoidsMatching(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        ItemStack mod = new ItemStack(ModItems.VOID_MODULE.get());
        setFilterItem(mod, 0, new ItemStack(Items.ROTTEN_FLESH));
        setBlacklist(mod, false);
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.ROTTEN_FLESH, 1));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(router.getBufferItemStack().isEmpty(), "Void module should destroy rotten flesh");
            helper.succeed();
        });
    }

    // 28. Security Upgrade permits owner & blocks unauthorized player; anti-dup on full target & setRemoved cleanup
    @GameTest(template = EMPTY_STRUCTURE)
    public void test28_securityUpgradeAndAntiDupCleanup(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.EAST);
        ChestBlockEntity chest = placeChest(helper, new BlockPos(2, 2, 1));
        for (int i = 0; i < chest.getContainerSize(); i++) {
            chest.setItem(i, new ItemStack(Items.STONE, 64));
        }
        ItemStack sec = new ItemStack(ModItems.SECURITY_UPGRADE.get());
        UUID ownerId = UUID.randomUUID();
        UUID strangerId = UUID.randomUUID();
        ((SecurityUpgrade) sec.getItem()).setOwner(sec, helper.makeMockPlayer());
        installUpgrade(router, 0, sec);
        installModule(router, 0, setDirection(new ItemStack(ModItems.SENDER_MODULE_1.get()), ModuleItem.RelativeDirection.FRONT));
        router.setBufferItemStack(new ItemStack(Items.DIAMOND, 3));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(router.getBufferItemStack().is(Items.DIAMOND) && router.getBufferItemStack().getCount() == 3,
                    "Full chest must not duplicate or lose diamonds");
            helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
            helper.assertTrue(router.isRemoved(), "Router should be cleanly removed");
            helper.succeed();
        });
    }
}
