package me.desht.modularrouters.integration.emi;

import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import me.desht.modularrouters.client.ClientPacketDistributor;
import me.desht.modularrouters.client.gui.ModularRouterScreen;
import me.desht.modularrouters.client.gui.filter.BulkItemFilterScreen;
import me.desht.modularrouters.client.gui.module.ModuleScreen;
import me.desht.modularrouters.container.FilterSlot;
import me.desht.modularrouters.item.augment.AugmentItem;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.item.upgrade.UpgradeItem;
import me.desht.modularrouters.network.messages.ModuleFilterMessage;
import me.desht.modularrouters.porting.fluids.FluidStack;
import me.desht.modularrouters.porting.fluids.FluidUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

public class EMIModularRoutersPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        registry.addGenericDragDropHandler(new FilterSlotDragDropHandler());
        registry.addExclusionArea(ModularRouterScreen.class, (screen, consumer) -> {
            for (Rect2i area : screen.getExtraArea()) {
                consumer.accept(new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight()));
            }
        });

        for (var item : BuiltInRegistries.ITEM) {
            if (item instanceof ModuleItem) {
                registry.addAlias(EmiStack.of(item), Component.literal("Modular Router Module"));
            } else if (item instanceof UpgradeItem) {
                registry.addAlias(EmiStack.of(item), Component.literal("Modular Router Upgrade"));
            } else if (item instanceof AugmentItem) {
                registry.addAlias(EmiStack.of(item), Component.literal("Modular Router Module Augment"));
            }
        }
    }

    private static ItemStack resolveGhostStack(EmiIngredient ingredient) {
        if (ingredient == null || ingredient.isEmpty()) {
            return ItemStack.EMPTY;
        }
        for (EmiStack emiStack : ingredient.getEmiStacks()) {
            if (emiStack.isEmpty()) {
                continue;
            }
            ItemStack itemStack = emiStack.getItemStack();
            if (!itemStack.isEmpty()) {
                return itemStack.copyWithCount(1);
            }
            Fluid fluid = emiStack.getKeyOfType(Fluid.class);
            if (fluid != null) {
                ItemStack bucket = FluidUtil.getFilledBucket(new FluidStack(fluid, 1000));
                if (!bucket.isEmpty()) {
                    return bucket;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean isSupportedFilterScreen(Screen screen) {
        return screen instanceof ModuleScreen || screen instanceof BulkItemFilterScreen;
    }

    private static final class FilterSlotDragDropHandler implements EmiDragDropHandler<Screen> {
        @Override
        public boolean dropStack(Screen screen, EmiIngredient stack, int x, int y) {
            if (!isSupportedFilterScreen(screen) || !(screen instanceof AbstractContainerScreen<?> containerScreen)) {
                return false;
            }
            ItemStack ghostStack = resolveGhostStack(stack);
            if (ghostStack.isEmpty()) {
                return false;
            }
            for (Slot slot : containerScreen.getMenu().slots) {
                if (slot instanceof FilterSlot && slot.mayPlace(ghostStack)) {
                    int sx = containerScreen.leftPos + slot.x;
                    int sy = containerScreen.topPos + slot.y;
                    if (x >= sx && x < sx + 16 && y >= sy && y < sy + 16) {
                        ClientPacketDistributor.sendToServer(new ModuleFilterMessage(slot.index, ghostStack));
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public void render(Screen screen, EmiIngredient dragged, GuiGraphics draw, int mouseX, int mouseY, float delta) {
            if (!isSupportedFilterScreen(screen) || !(screen instanceof AbstractContainerScreen<?> containerScreen)) {
                return;
            }
            ItemStack ghostStack = resolveGhostStack(dragged);
            if (ghostStack.isEmpty()) {
                return;
            }
            for (Slot slot : containerScreen.getMenu().slots) {
                if (slot instanceof FilterSlot && slot.mayPlace(ghostStack)) {
                    int sx = containerScreen.leftPos + slot.x;
                    int sy = containerScreen.topPos + slot.y;
                    draw.fill(sx, sy, sx + 16, sy + 16, 0x8822BB33);
                }
            }
        }
    }
}
