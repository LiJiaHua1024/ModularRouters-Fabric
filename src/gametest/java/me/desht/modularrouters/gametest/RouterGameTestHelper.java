package me.desht.modularrouters.gametest;

import me.desht.modularrouters.block.ModularRouterBlock;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.container.handler.AugmentHandler;
import me.desht.modularrouters.core.ModBlocks;
import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.ModuleTargetList;
import me.desht.modularrouters.logic.settings.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import me.desht.modularrouters.porting.items.ItemHandlerHelper;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

public final class RouterGameTestHelper {
    private RouterGameTestHelper() {
    }

    public static RouterWrapper placeRouter(GameTestHelper helper, int x, int y, int z) {
        return placeRouter(helper, x, y, z, Direction.NORTH);
    }

    public static RouterWrapper placeRouter(GameTestHelper helper, int x, int y, int z, Direction facing) {
        helper.setBlock(x, y, z, ModBlocks.MODULAR_ROUTER.get().defaultBlockState().setValue(ModularRouterBlock.FACING, facing));
        return new RouterWrapper(helper.<ModularRouterBlockEntity>getBlockEntity(new BlockPos(x, y, z)), helper);
    }

    public static ChestBlockEntity placeChest(GameTestHelper helper, int x, int y, int z) {
        helper.setBlock(x, y, z, net.minecraft.world.level.block.Blocks.CHEST);
        return helper.<ChestBlockEntity>getBlockEntity(new BlockPos(x, y, z));
    }

    public record RouterWrapper(ModularRouterBlockEntity router, GameTestHelper helper) {
        public ItemStack addDirectionalModule(Supplier<? extends Item> module, RelativeDirection direction) {
            ItemStack stack = module.get().getDefaultInstance();
            stack.set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettingsBuilder.create().facing(direction).build());
            return addModule(stack);
        }

        public ItemStack addTargetedModule(Supplier<? extends Item> module, int x, int y, int z, Direction face) {
            return addTargetedModule(module, List.of(target(x, y, z, face)));
        }

        public ItemStack addTargetedModule(Supplier<? extends Item> module, List<ModuleTarget> targets) {
            ItemStack stack = module.get().getDefaultInstance();
            stack.set(ModDataComponents.MODULE_TARGET_LIST.get(), new ModuleTargetList(targets));
            return addModule(stack);
        }

        public ModuleTarget target(int x, int y, int z, Direction face) {
            return new ModuleTarget(helper.getLevel(), helper.absolutePos(new BlockPos(x, y, z)), face);
        }

        public ItemStack addModule(ItemStack module) {
            ItemHandlerHelper.insertItem(router.getModules(), module, false);
            return module;
        }

        public ItemStack addUpgrade(ItemStack upgrade) {
            ItemHandlerHelper.insertItem(router.getUpgrades(), upgrade, false);
            return upgrade;
        }

        public ItemStack insertBuffer(ItemStack stack) {
            router.insertBuffer(stack);
            return stack;
        }

        public void modifyModuleSettings(int index, UnaryOperator<ModuleSettingsBuilder> mod) {
            modifyModule(index, stack -> stack.set(ModDataComponents.COMMON_MODULE_SETTINGS.get(),
                    mod.apply(new ModuleSettingsBuilder(stack.get(ModDataComponents.COMMON_MODULE_SETTINGS.get()))).build()));
        }

        public void modifyModule(int index, Consumer<ItemStack> mod) {
            ItemStack module = router.getModules().getStackInSlot(index).copy();
            mod.accept(module);
            router.getModules().setStackInSlot(index, module);
        }

        public void modifyAugments(int moduleIndex, Consumer<AugmentHandler> handler) {
            modifyModule(moduleIndex, stack -> handler.accept(new AugmentHandler(stack, router)));
        }

        public void clearBuffer() {
            router.extractBuffer(router.getBufferItemStack().getCount());
        }

        public ItemStack getBuffer() {
            return router.getBufferItemStack();
        }

        public void assertBuffer(Item item, int count) {
            helper.assertValueEqual(getBuffer().getItem(), item, "router buffer item");
            helper.assertValueEqual(getBuffer().getCount(), count, "router buffer count");
        }

        public void assertBufferEmpty() {
            helper.assertTrue(getBuffer().isEmpty(), "router buffer is not empty");
        }

        public int routerTicks(int routerTicks) {
            return (20 - IntStream.range(0, router.getUpgradeSlotCount())
                    .mapToObj(router.getUpgrades()::getStackInSlot)
                    .filter(stack -> !stack.isEmpty() && stack.is(ModItems.SPEED_UPGRADE.get()))
                    .mapToInt(ItemStack::getCount).sum() * 2) * routerTicks + 1;
        }
    }

    public static class ModuleSettingsBuilder {
        private ModuleFlags flags;
        private RelativeDirection facing;
        private ModuleTermination termination;
        private RedstoneBehaviour redstoneBehaviour;
        private int regulatorAmount;

        public static ModuleSettingsBuilder create() {
            return new ModuleSettingsBuilder(ModuleSettings.DEFAULT);
        }

        public ModuleSettingsBuilder(ModuleSettings settings) {
            flags = settings.flags();
            facing = settings.facing();
            termination = settings.termination();
            redstoneBehaviour = settings.redstoneBehaviour();
            regulatorAmount = settings.regulatorAmount();
        }

        public ModuleSettingsBuilder facing(RelativeDirection facing) {
            this.facing = facing;
            return this;
        }

        public ModuleSettingsBuilder flags(ModuleFlags flags) {
            this.flags = flags;
            return this;
        }

        public ModuleSettingsBuilder termination(ModuleTermination termination) {
            this.termination = termination;
            return this;
        }

        public ModuleSettingsBuilder redstone(RedstoneBehaviour redstoneBehaviour) {
            this.redstoneBehaviour = redstoneBehaviour;
            return this;
        }

        public ModuleSettingsBuilder regulated(int amount) {
            regulatorAmount = amount;
            return this;
        }

        public ModuleSettings build() {
            return new ModuleSettings(flags, facing, termination, redstoneBehaviour, regulatorAmount);
        }
    }
}
