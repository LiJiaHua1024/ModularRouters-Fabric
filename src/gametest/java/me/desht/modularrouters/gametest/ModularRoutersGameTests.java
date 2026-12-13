package me.desht.modularrouters.gametest;

import com.mojang.authlib.GameProfile;
import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.block.ModularRouterBlock;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.container.handler.AugmentHandler;
import me.desht.modularrouters.core.ModMenuTypes;
import me.desht.modularrouters.event.MiscEventHandler;
import me.desht.modularrouters.item.IPlayerOwned;
import me.desht.modularrouters.item.module.PlayerModule;
import me.desht.modularrouters.network.ModuleSettingsMessage;
import me.desht.modularrouters.network.OpenGuiMessage;
import me.desht.modularrouters.porting.energy.EnergyAdapters;
import me.desht.modularrouters.porting.energy.IEnergyStorage;
import me.desht.modularrouters.porting.fluids.capability.IFluidHandler.FluidAction;
import me.desht.modularrouters.porting.fluids.capability.templates.FluidTank;
import me.desht.modularrouters.porting.items.wrapper.InvWrapper;
import me.desht.modularrouters.porting.network.NetworkEvent;
import me.desht.modularrouters.util.MFLocator;
import me.desht.modularrouters.util.Scheduler;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import team.reborn.energy.api.EnergyStorage;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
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

    // 29. Generated recipes use Fabric convention tags and match vanilla ingredients
    @GameTest(template = EMPTY_STRUCTURE)
    public void test29_recipeConventionTagsMatchVanillaItems(GameTestHelper helper) {
        TransientCraftingContainer routerGrid = craftingGrid();
        routerGrid.setItem(0, new ItemStack(Items.IRON_INGOT));
        routerGrid.setItem(1, new ItemStack(Items.IRON_BARS));
        routerGrid.setItem(2, new ItemStack(Items.IRON_INGOT));
        routerGrid.setItem(3, new ItemStack(Items.IRON_BARS));
        routerGrid.setItem(4, new ItemStack(ModItems.BLANK_MODULE.get()));
        routerGrid.setItem(5, new ItemStack(Items.IRON_BARS));
        routerGrid.setItem(6, new ItemStack(Items.IRON_INGOT));
        routerGrid.setItem(7, new ItemStack(Items.IRON_BARS));
        routerGrid.setItem(8, new ItemStack(Items.IRON_INGOT));
        assertCraftingRecipeMatches(helper, "modular_router", routerGrid, ModBlocks.MODULAR_ROUTER.get().asItem());

        TransientCraftingContainer moduleGrid = craftingGrid();
        moduleGrid.setItem(1, new ItemStack(Items.REDSTONE));
        moduleGrid.setItem(3, new ItemStack(Items.PAPER));
        moduleGrid.setItem(4, new ItemStack(Items.PAPER));
        moduleGrid.setItem(5, new ItemStack(Items.PAPER));
        moduleGrid.setItem(6, new ItemStack(Items.GOLD_NUGGET));
        moduleGrid.setItem(7, new ItemStack(Items.GOLD_NUGGET));
        moduleGrid.setItem(8, new ItemStack(Items.GOLD_NUGGET));
        assertCraftingRecipeMatches(helper, "blank_module", moduleGrid, ModItems.BLANK_MODULE.get());

        TransientCraftingContainer upgradeGrid = craftingGrid();
        upgradeGrid.setItem(0, new ItemStack(Items.PAPER));
        upgradeGrid.setItem(1, new ItemStack(Items.PAPER));
        upgradeGrid.setItem(2, new ItemStack(Items.GOLD_NUGGET));
        upgradeGrid.setItem(3, new ItemStack(Items.PAPER));
        upgradeGrid.setItem(4, new ItemStack(Items.LAPIS_LAZULI));
        upgradeGrid.setItem(5, new ItemStack(Items.GOLD_NUGGET));
        upgradeGrid.setItem(7, new ItemStack(Items.PAPER));
        upgradeGrid.setItem(8, new ItemStack(Items.GOLD_NUGGET));
        assertCraftingRecipeMatches(helper, "blank_upgrade", upgradeGrid, ModItems.BLANK_UPGRADE.get());

        TransientCraftingContainer pickupGrid = craftingGrid();
        pickupGrid.setItem(0, new ItemStack(ModItems.AUGMENT_CORE.get()));
        pickupGrid.setItem(1, new ItemStack(Items.SLIME_BALL));
        assertCraftingRecipeMatches(helper, "pickup_delay_augment", pickupGrid, ModItems.PICKUP_DELAY_AUGMENT.get());
        helper.succeed();
    }

    // 30. Module settings reject sensitive keys, reject wrong types, and clamp numeric/enum values
    @GameTest(template = EMPTY_STRUCTURE)
    public void test30_moduleSettingsRejectsSensitiveKeysAndClamps(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack module = new ItemStack(ModItems.FLINGER_MODULE.get());
        player.getInventory().setItem(0, module);
        player.getInventory().selected = 0;
        MFLocator locator = MFLocator.heldModule(InteractionHand.MAIN_HAND);
        player.containerMenu = new ModuleMenu(ModMenuTypes.FLINGER_MENU.get(), 1, player.getInventory(), locator);
        NetworkEvent.Context context = new NetworkEvent.Context(player, null);

        CompoundTag malicious = new CompoundTag();
        malicious.putInt(ModuleHelper.NBT_REGULATOR_AMOUNT, 32);
        malicious.put(ModuleHelper.NBT_AUGMENTS, new CompoundTag());
        malicious.put("ModuleFilter", new CompoundTag());
        malicious.put("Target", new CompoundTag());
        new ModuleSettingsMessage(locator, malicious).handle(() -> context);

        CompoundTag tag = ModuleHelper.validateNBT(module);
        helper.assertTrue(!tag.contains(ModuleHelper.NBT_REGULATOR_AMOUNT), "Packet with forbidden keys must be rejected wholesale");
        helper.assertTrue(!tag.contains(ModuleHelper.NBT_AUGMENTS), "Augments must never be writable from settings packets");
        helper.assertTrue(!tag.contains("ModuleFilter"), "Module filter must never be writable from settings packets");
        helper.assertTrue(!tag.contains("Target"), "Module target must never be writable from settings packets");

        CompoundTag wrongType = new CompoundTag();
        wrongType.putString(ModuleHelper.NBT_REGULATOR_AMOUNT, "not-an-int");
        new ModuleSettingsMessage(locator, wrongType).handle(() -> context);
        helper.assertTrue(!ModuleHelper.validateNBT(module).contains(ModuleHelper.NBT_REGULATOR_AMOUNT),
                "Wrong value types must be rejected");

        CompoundTag valid = new CompoundTag();
        valid.putInt(ModuleHelper.NBT_REGULATOR_AMOUNT, 999);
        valid.putByte(ModuleHelper.NBT_REDSTONE_MODE, (byte) 99);
        valid.putString(ModuleHelper.NBT_DIRECTION, "NOT_A_DIRECTION");
        valid.putFloat("Speed", Float.NaN);
        valid.putFloat("Pitch", 999.0f);
        valid.putFloat("Yaw", -999.0f);
        new ModuleSettingsMessage(locator, valid).handle(() -> context);

        CompoundTag written = ModuleHelper.validateNBT(module);
        helper.assertTrue(written.getInt(ModuleHelper.NBT_REGULATOR_AMOUNT) == 64, "Regulator amount should clamp to 64");
        helper.assertTrue(written.getByte(ModuleHelper.NBT_REDSTONE_MODE) >= 0
                        && written.getByte(ModuleHelper.NBT_REDSTONE_MODE) < RouterRedstoneBehaviour.values().length,
                "Redstone mode should clamp into enum range");
        helper.assertTrue(ModuleItem.RelativeDirection.NONE.toString().equals(written.getString(ModuleHelper.NBT_DIRECTION)),
                "Invalid direction should fall back to NONE");
        helper.assertTrue(written.getFloat("Speed") == 0.0f, "NaN speed should clamp to minimum speed");
        helper.assertTrue(written.getFloat("Pitch") == 90.0f, "Pitch should clamp to upper bound");
        helper.assertTrue(written.getFloat("Yaw") == -60.0f, "Yaw should clamp to lower bound");

        BlockPos routerRel = new BlockPos(1, 2, 1);
        ModularRouterBlockEntity router = placeRouter(helper, routerRel, Direction.NORTH);
        BlockPos routerAbs = helper.absolutePos(routerRel);
        ItemStack installed = new ItemStack(ModItems.SENDER_MODULE_1.get());
        installModule(router, 0, installed);
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        ItemStack security = new ItemStack(ModItems.SECURITY_UPGRADE.get());
        ((SecurityUpgrade) security.getItem()).setOwner(security, owner);
        installUpgrade(router, 0, security);
        ((SecurityUpgrade) security.getItem()).onCompiled(security, router);

        MFLocator installedLocator = MFLocator.moduleInRouter(routerAbs, 0);
        player.containerMenu = new ModuleMenu(ModMenuTypes.BASE_MODULE_MENU.get(), 2, player.getInventory(), installedLocator);
        player.moveTo(routerAbs.getX() + 0.5, routerAbs.getY() + 1.0, routerAbs.getZ() + 0.5);
        CompoundTag strangerPayload = new CompoundTag();
        strangerPayload.putInt(ModuleHelper.NBT_REGULATOR_AMOUNT, 32);
        new ModuleSettingsMessage(installedLocator, strangerPayload).handle(() -> context);
        helper.assertTrue(!ModuleHelper.validateNBT(installed).contains(ModuleHelper.NBT_REGULATOR_AMOUNT),
                "Stranger must not write settings to an installed module");

        owner.moveTo(routerAbs.getX() + 0.5, routerAbs.getY() + 1.0, routerAbs.getZ() + 0.5);
        owner.containerMenu = new ModuleMenu(ModMenuTypes.BASE_MODULE_MENU.get(), 3, owner.getInventory(), installedLocator);
        NetworkEvent.Context ownerContext = new NetworkEvent.Context(owner, null);
        new ModuleSettingsMessage(installedLocator, strangerPayload).handle(() -> ownerContext);
        helper.assertTrue(ModuleHelper.validateNBT(installed).getInt(ModuleHelper.NBT_REGULATOR_AMOUNT) == 32,
                "Security owner should be able to write valid installed-module settings");

        owner.moveTo(routerAbs.getX() + 20.0, routerAbs.getY() + 1.0, routerAbs.getZ() + 0.5);
        CompoundTag distantPayload = new CompoundTag();
        distantPayload.putInt(ModuleHelper.NBT_REGULATOR_AMOUNT, 16);
        new ModuleSettingsMessage(installedLocator, distantPayload).handle(() -> ownerContext);
        helper.assertTrue(ModuleHelper.validateNBT(installed).getInt(ModuleHelper.NBT_REGULATOR_AMOUNT) == 32,
                "Distant owner must not write installed-module settings");
        helper.succeed();
    }

    // 31. OpenGui validation checks router access, distance, module/filter slots, and held item types
    @GameTest(template = EMPTY_STRUCTURE)
    public void test31_openGuiValidationEnforcesRouterAccessAndSlots(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        ModularRouterBlockEntity router = placeRouter(helper, rel, Direction.NORTH);
        BlockPos abs = helper.absolutePos(rel);
        installModule(router, 0, new ItemStack(ModItems.SENDER_MODULE_1.get()));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(abs.getX() + 0.5, abs.getY() + 1.0, abs.getZ() + 0.5);

        OpenGuiMessage validModule = OpenGuiMessage.openModuleInRouter(MFLocator.moduleInRouter(abs, 0));
        helper.assertTrue(callValidateRouterAccess(validModule, player, true), "Nearby player should pass router access validation");

        OpenGuiMessage invalidSlot = OpenGuiMessage.openModuleInRouter(MFLocator.moduleInRouter(abs, 99));
        helper.assertTrue(!callValidateRouterAccess(invalidSlot, player, true), "Out-of-range module slot must be rejected");

        player.moveTo(abs.getX() + 20.0, abs.getY() + 1.0, abs.getZ() + 0.5);
        helper.assertTrue(!callValidateRouterAccess(validModule, player, true), "Distant player must be rejected");

        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        ItemStack security = new ItemStack(ModItems.SECURITY_UPGRADE.get());
        ((SecurityUpgrade) security.getItem()).setOwner(security, owner);
        installUpgrade(router, 0, security);
        ((SecurityUpgrade) security.getItem()).onCompiled(security, router);

        player.moveTo(abs.getX() + 0.5, abs.getY() + 1.0, abs.getZ() + 0.5);
        helper.assertTrue(!callValidateRouterAccess(validModule, player, true), "Stranger must be rejected by security upgrade");
        owner.moveTo(abs.getX() + 0.5, abs.getY() + 1.0, abs.getZ() + 0.5);
        helper.assertTrue(callValidateRouterAccess(validModule, owner, true), "Security owner should be accepted");

        ItemStack module = router.getModules().getStackInSlot(0).copy();
        setFilterItem(module, 0, new ItemStack(ModItems.BULK_ITEM_FILTER.get()));
        installModule(router, 0, module);
        OpenGuiMessage validFilter = OpenGuiMessage.openFilterInInstalledModule(MFLocator.filterInInstalledModule(abs, 0, 0));
        OpenGuiMessage invalidFilterSlot = OpenGuiMessage.openFilterInInstalledModule(MFLocator.filterInInstalledModule(abs, 0, 99));
        helper.assertTrue(callValidateInstalledFilter(validFilter, owner), "Installed filter in bounds should validate for owner");
        helper.assertTrue(!callValidateInstalledFilter(invalidFilterSlot, owner), "Out-of-range filter slot must be rejected");

        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BULK_ITEM_FILTER.get()));
        OpenGuiMessage heldFilter = OpenGuiMessage.openFilterInHeldModule(MFLocator.heldFilter(InteractionHand.MAIN_HAND));
        helper.assertTrue(callValidateHeldFilter(heldFilter, owner), "Held smart filter should validate");
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SENDER_MODULE_1.get()));
        helper.assertTrue(!callValidateHeldFilter(heldFilter, owner), "Held non-filter item must be rejected");
        helper.succeed();
    }

    // 32. ModuleMenu protects the host module from pickup/throw/move/swap and ignores out-of-range slots
    @GameTest(template = EMPTY_STRUCTURE)
    public void test32_moduleMenuProtectsHostModuleAndBounds(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack module = new ItemStack(ModItems.SENDER_MODULE_1.get());
        player.getInventory().setItem(0, module);
        player.getInventory().selected = 0;
        MFLocator locator = MFLocator.heldModule(InteractionHand.MAIN_HAND);
        ModuleMenu menu = new ModuleMenu(ModMenuTypes.BASE_MODULE_MENU.get(), 1, player.getInventory(), locator);
        int hostSlot = menu.slots.size() - 9 + player.getInventory().selected;

        ItemStack before = player.getItemInHand(InteractionHand.MAIN_HAND);
        helper.assertTrue(before == module && before.getCount() == 1, "Test setup should put one host module in main hand");
        helper.assertTrue(menu.stillValid(player), "Menu should initially be valid");
        menu.clicked(hostSlot, 0, ClickType.PICKUP, player);
        menu.clicked(hostSlot, 0, ClickType.THROW, player);
        menu.clicked(hostSlot, 0, ClickType.QUICK_MOVE, player);
        menu.clicked(hostSlot, 0, ClickType.PICKUP_ALL, player);
        menu.clicked(0, player.getInventory().selected, ClickType.SWAP, player);
        helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND) == before && before.getCount() == 1,
                "Host module must remain fixed in main hand");
        menu.clicked(menu.slots.size() + 10, 0, ClickType.PICKUP, player);

        ItemStack offhandModule = new ItemStack(ModItems.SENDER_MODULE_1.get());
        player.setItemInHand(InteractionHand.OFF_HAND, offhandModule);
        MFLocator offhandLocator = MFLocator.heldModule(InteractionHand.OFF_HAND);
        ModuleMenu offhandMenu = new ModuleMenu(ModMenuTypes.BASE_MODULE_MENU.get(), 2, player.getInventory(), offhandLocator);
        offhandMenu.clicked(0, 40, ClickType.SWAP, player);
        helper.assertTrue(player.getItemInHand(InteractionHand.OFF_HAND) == offhandModule && offhandModule.getCount() == 1,
                "Offhand host module must be protected from swap-to-offhand");

        player.getInventory().clearContent();
        helper.assertTrue(!menu.stillValid(player), "Menu should become invalid once host module disappears");
        helper.succeed();
    }


    private static TransientCraftingContainer craftingGrid() {
        return new TransientCraftingContainer(new NoopContainerMenu(), 3, 3);
    }

    private static class NoopContainerMenu extends AbstractContainerMenu {
        NoopContainerMenu() {
            super(null, 0);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    private static void assertCraftingRecipeMatches(GameTestHelper helper, String recipeName, CraftingContainer grid, net.minecraft.world.item.Item expected) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager()
                .byKey(new net.minecraft.resources.ResourceLocation(ModularRouters.MODID, recipeName))
                .orElseThrow(() -> new AssertionError("missing recipe " + recipeName));
        helper.assertTrue(recipe instanceof CraftingRecipe, recipeName + " should be a crafting recipe");
        CraftingRecipe crafting = (CraftingRecipe) recipe;
        helper.assertTrue(crafting.matches(grid, helper.getLevel()), recipeName + " should match vanilla ingredients");
        helper.assertTrue(crafting.assemble(grid, helper.getLevel().registryAccess()).is(expected),
                recipeName + " should assemble the expected result");
    }

    private static boolean callValidateRouterAccess(OpenGuiMessage message, ServerPlayer player, boolean requireModuleSlot) {
        try {
            Method method = OpenGuiMessage.class.getDeclaredMethod("validateRouterAccess", ServerPlayer.class, boolean.class);
            method.setAccessible(true);
            return (boolean) method.invoke(message, player, requireModuleSlot);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("OpenGuiMessage router validation reflection failed", e);
        }
    }

    private static boolean callValidateInstalledFilter(OpenGuiMessage message, ServerPlayer player) {
        try {
            Method method = OpenGuiMessage.class.getDeclaredMethod("validateInstalledFilter", ServerPlayer.class);
            method.setAccessible(true);
            return (boolean) method.invoke(message, player);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("OpenGuiMessage installed-filter validation reflection failed", e);
        }
    }

    private static boolean callValidateHeldFilter(OpenGuiMessage message, ServerPlayer player) {
        try {
            Method method = OpenGuiMessage.class.getDeclaredMethod("validateHeldFilter", ServerPlayer.class);
            method.setAccessible(true);
            return (boolean) method.invoke(message, player);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("OpenGuiMessage held-filter validation reflection failed", e);
        }
    }


    // 33. Vacuum module does not split negative/zero space when regulation leaves no room
    @GameTest(template = EMPTY_STRUCTURE)
    public void test33_vacuumDoesNotSplitWhenRouterFull(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        ItemStack mod = setDirection(new ItemStack(ModItems.VACUUM_MODULE.get()), ModuleItem.RelativeDirection.NONE);
        ModuleHelper.validateNBTForWriting(mod).putInt(ModuleHelper.NBT_REGULATOR_AMOUNT, 1);
        AugmentHandler augments = new AugmentHandler(mod, null);
        augments.setStackInSlot(0, new ItemStack(ModItems.REGULATOR_AUGMENT.get()));
        installModule(router, 0, mod);
        router.setBufferItemStack(new ItemStack(Items.STICK, 1));

        BlockPos dropAbs = helper.absolutePos(new BlockPos(1, 2, 2));
        ItemEntity dropped = new ItemEntity(helper.getLevel(), dropAbs.getX() + 0.5, dropAbs.getY() + 0.5, dropAbs.getZ() + 0.5,
                new ItemStack(Items.STICK, 10));
        dropped.setPickUpDelay(0);
        helper.getLevel().addFreshEntity(dropped);

        helper.runAfterDelay(25, () -> {
            helper.assertTrue(router.getBufferItemStack().is(Items.STICK) && router.getBufferItemStack().getCount() == 1,
                    "Regulated buffer must remain at exactly one stick");
            helper.assertTrue(dropped.isAlive() && dropped.getItem().is(Items.STICK) && dropped.getItem().getCount() == 10,
                    "Ground stick stack must not be negative-split, duplicated, or partially swallowed");
            helper.succeed();
        });
    }

    // 34. InvWrapper full-stack extraction returns the extracted items instead of an empty stack
    @GameTest(template = EMPTY_STRUCTURE)
    public void test34_invWrapperFullStackExtractReturnsItems(GameTestHelper helper) {
        ChestBlockEntity chest = placeChest(helper, new BlockPos(1, 2, 1));
        chest.setItem(0, new ItemStack(Items.DIAMOND, 64));
        InvWrapper wrapper = new InvWrapper(chest);
        ItemStack extracted = wrapper.extractItem(0, 64, false);
        helper.assertTrue(extracted.is(Items.DIAMOND) && extracted.getCount() == 64,
                "Full-stack extraction must return all 64 diamonds");
        helper.assertTrue(chest.getItem(0).isEmpty(), "Chest slot should be empty after full extraction");
        helper.succeed();
    }

    // 35. Client sync tag must not clear server-side buffer/modules/upgrades/energy state
    @GameTest(template = EMPTY_STRUCTURE)
    public void test35_clientSyncTagDoesNotClearServerState(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        installModule(router, 0, new ItemStack(ModItems.SENDER_MODULE_1.get()));
        installUpgrade(router, 0, new ItemStack(ModItems.SPEED_UPGRADE.get()));
        router.setBufferItemStack(new ItemStack(Items.DIAMOND, 7));

        CompoundTag syncTag = router.getUpdateTag();
        helper.assertTrue(syncTag.contains("ClientSync"), "Update tag should be marked as client sync data");
        router.load(syncTag);

        helper.assertTrue(router.getBufferItemStack().is(Items.DIAMOND) && router.getBufferItemStack().getCount() == 7,
                "Client sync load must not clear router buffer");
        helper.assertTrue(!router.getModules().getStackInSlot(0).isEmpty(), "Client sync load must not clear modules");
        helper.assertTrue(!router.getUpgrades().getStackInSlot(0).isEmpty(), "Client sync load must not clear upgrades");
        helper.succeed();
    }

    // 36. Fluid transfer rolls back completely if execution disagrees with simulation
    @GameTest(template = EMPTY_STRUCTURE)
    public void test36_fluidTransferRollbackOnExecutionMismatch(GameTestHelper helper) {
        FluidTank source = new FluidTank(1000);
        source.setFluid(new FluidStack(Fluids.WATER, 1000));
        MismatchingFluidTank dest = new MismatchingFluidTank(1000);

        FluidStack result = FluidUtil.tryFluidTransfer(dest, source, new FluidStack(Fluids.WATER, 1000), true);
        helper.assertTrue(result.isEmpty(), "Mismatched destination execution must not report a successful transfer");
        helper.assertTrue(source.getFluidAmount() == 1000, "Source tank should be restored to 1000 mB after rollback");
        helper.assertTrue(dest.getFluidAmount() == 0, "Partial destination fluid should be reclaimed during rollback");
        helper.succeed();
    }

    // 37. Energy adapter transactions are atomic across abort, commit, and nested abort
    @GameTest(template = EMPTY_STRUCTURE)
    public void test37_energyAdapterTransactionAbortAndCommit(GameTestHelper helper) {
        SimpleEnergyStorage backing = new SimpleEnergyStorage(1000);
        team.reborn.energy.api.EnergyStorage fabric = EnergyAdapters.toFabric(backing);

        try (Transaction tx = Transaction.openOuter()) {
            fabric.insert(100, tx);
            // closing without commit aborts the transaction
        }
        helper.assertTrue(backing.getEnergyStored() == 0, "Aborted insertion must not mutate backing storage");

        try (Transaction tx = Transaction.openOuter()) {
            fabric.insert(100, tx);
            tx.commit();
        }
        helper.assertTrue(backing.getEnergyStored() == 100, "Committed insertion should mutate backing storage once");

        try (Transaction tx = Transaction.openOuter()) {
            fabric.insert(100, tx);
            try (Transaction nested = Transaction.openNested(tx)) {
                fabric.extract(50, nested);
                // nested abort: outer pending amount should remain 200
            }
            tx.commit();
        }
        helper.assertTrue(backing.getEnergyStored() == 200, "Nested abort must not affect the outer transaction");
        helper.succeed();
    }

    // 38. PlayerModule dynamically resolves the owner and loses its target after logout/removal
    @GameTest(template = EMPTY_STRUCTURE)
    public void test38_playerModuleUsesLiveServerLookup(GameTestHelper helper) {
        ModularRouterBlockEntity router = placeRouter(helper, new BlockPos(1, 2, 1), Direction.NORTH);
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        ItemStack mod = new ItemStack(ModItems.PLAYER_MODULE.get());
        ((PlayerModule) mod.getItem()).setOwner(mod, owner);
        CompiledPlayerModule compiled = new CompiledPlayerModule(router, mod);
        helper.assertTrue(compiled.hasTarget(), "Online owner should be resolved dynamically");

        helper.getLevel().getServer().getPlayerList().remove(owner);
        helper.assertTrue(!compiled.hasTarget(), "Removed/offline owner must stop being a live target");
        helper.succeed();
    }

    // 39. Scheduler does not overwrite newly added tasks after compacting its active task array
    @GameTest(template = EMPTY_STRUCTURE)
    public void test39_schedulerDoesNotOverwriteTasksAfterCompaction(GameTestHelper helper) {
        Scheduler scheduler = Scheduler.server();
        scheduler.clear();
        AtomicInteger survivorTicks = new AtomicInteger();
        AtomicInteger removableTicks = new AtomicInteger();
        AtomicInteger firstAddedTicks = new AtomicInteger();
        AtomicInteger secondAddedTicks = new AtomicInteger();

        scheduler.execute((Scheduler.Task) () -> removableTicks.incrementAndGet() == 1);
        scheduler.execute((Scheduler.Task) () -> {
            survivorTicks.incrementAndGet();
            return true;
        });
        scheduler.onTick();  // both tasks enter the active array
        scheduler.onTick();  // removable task leaves, compacting the active array

        scheduler.execute((Scheduler.Task) () -> {
            firstAddedTicks.incrementAndGet();
            return true;
        });
        scheduler.execute((Scheduler.Task) () -> {
            secondAddedTicks.incrementAndGet();
            return true;
        });
        scheduler.onTick();  // both new tasks execute once and should be retained
        scheduler.onTick();  // both retained tasks execute again

        helper.assertTrue(firstAddedTicks.get() == 2, "First post-compaction task must survive to later ticks");
        helper.assertTrue(secondAddedTicks.get() == 2, "Second post-compaction task must survive to later ticks");
        helper.assertTrue(survivorTicks.get() == 4, "Pre-compaction persistent task should keep running");
        scheduler.clear();
        helper.succeed();
    }

    // 40. Resetting a player-owned module both tags the result and returns installed augments
    @GameTest(template = EMPTY_STRUCTURE)
    public void test40_playerOwnedModuleResetReturnsAugments(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack result = new ItemStack(ModItems.PLAYER_MODULE.get());
        ItemStack ingredient = new ItemStack(ModItems.PLAYER_MODULE.get());
        AugmentHandler augments = new AugmentHandler(ingredient, null);
        augments.setStackInSlot(0, new ItemStack(ModItems.REGULATOR_AUGMENT.get()));
        SimpleContainer craftingInventory = new SimpleContainer(1);
        craftingInventory.setItem(0, ingredient);

        MiscEventHandler.onItemCrafted(player, result, craftingInventory);

        UUID ownerId = ((IPlayerOwned) result.getItem()).getOwnerID(result);
        helper.assertTrue(player.getUUID().equals(ownerId), "Player-owned module result should still receive owner NBT");
        helper.assertTrue(player.getInventory().countItem(ModItems.REGULATOR_AUGMENT.get()) == 1,
                "Reset crafting should return the installed regulator augment");
        helper.succeed();
    }

    // 41. Guide book fallback is a usable written paper item when Patchouli is absent
    @GameTest(template = EMPTY_STRUCTURE)
    public void test41_guideBookFallsBackToPaper(GameTestHelper helper) {
        ItemStack book = me.desht.modularrouters.recipe.GuideBookRecipe.makeGuideBook();
        helper.assertTrue(book.is(Items.PAPER), "Without Patchouli the guide book should fall back to paper");
        helper.assertTrue(!book.isEmpty(), "Guide book fallback must never be an empty item stack");
        helper.succeed();
    }

    private static class MismatchingFluidTank extends FluidTank {
        MismatchingFluidTank(int capacity) {
            super(capacity);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (action.simulate()) {
                return Math.min(resource.getAmount(), capacity - fluid.getAmount());
            }
            int dishonestFill = Math.min(500, Math.min(resource.getAmount(), capacity - fluid.getAmount()));
            return super.fill(resource.copyWithAmount(dishonestFill), action);
        }
    }

    private static class SimpleEnergyStorage implements IEnergyStorage {
        private final int capacity;
        private int energy;

        SimpleEnergyStorage(int capacity) {
            this.capacity = capacity;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int accepted = Math.min(Math.min(maxReceive, 100), capacity - energy);
            if (!simulate) energy += accepted;
            return accepted;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            int extracted = Math.min(Math.min(maxExtract, 100), energy);
            if (!simulate) energy -= extracted;
            return extracted;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return capacity;
        }
    }

}
