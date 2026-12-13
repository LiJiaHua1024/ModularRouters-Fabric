package me.desht.modularrouters.integration.jei;

import me.desht.modularrouters.client.gui.ModularRouterScreen;
import me.desht.modularrouters.client.gui.filter.BulkItemFilterScreen;
import me.desht.modularrouters.client.gui.module.ModuleScreen;
import me.desht.modularrouters.item.augment.AugmentItem;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.item.upgrade.UpgradeItem;
import me.desht.modularrouters.porting.fluids.FluidStack;
import me.desht.modularrouters.porting.fluids.FluidUtil;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.fabric.constants.FabricTypes;
import mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IIngredientAliasRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static me.desht.modularrouters.util.MiscUtil.RL;

@JeiPlugin
public class JEIModularRoutersPlugin implements IModPlugin {
    static final Map<IIngredientType<?>, Function<Object, ItemStack>> STACK_CREATORS = new IdentityHashMap<>();

    @SuppressWarnings("unchecked")
    public static synchronized <T> void registerGhostStackCreator(IIngredientType<T> type, Function<T, ItemStack> creator) {
        STACK_CREATORS.put(type, object -> creator.apply((T) object));
    }

    public JEIModularRoutersPlugin() {
        registerGhostStackCreator(VanillaTypes.ITEM_STACK, Function.identity());
        registerGhostStackCreator(FabricTypes.FLUID_STACK, JEIModularRoutersPlugin::fluidToBucket);
    }

    private static ItemStack fluidToBucket(IJeiFluidIngredient fluid) {
        if (fluid == null || fluid.getFluidVariant() == null || fluid.getFluidVariant().isBlank()) {
            return ItemStack.EMPTY;
        }
        return FluidUtil.getFilledBucket(new FluidStack(fluid.getFluidVariant().getFluid(), 1000));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return RL("default");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(ModuleScreen.class, new ModuleScreenGhost());
        registration.addGhostIngredientHandler(BulkItemFilterScreen.class, new BulkFilterScreenGhost());

        registration.addGuiContainerHandler(ModularRouterScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(ModularRouterScreen routerScreen) {
                return routerScreen.getExtraArea();
            }
        });
    }

    @Override
    public void registerIngredientAliases(IIngredientAliasRegistration registration) {
        for (var item : BuiltInRegistries.ITEM) {
            if (item instanceof ModuleItem) {
                registration.addAlias(VanillaTypes.ITEM_STACK, item.getDefaultInstance(), "Modular Router Module");
            } else if (item instanceof UpgradeItem) {
                registration.addAlias(VanillaTypes.ITEM_STACK, item.getDefaultInstance(), "Modular Router Upgrade");
            } else if (item instanceof AugmentItem) {
                registration.addAlias(VanillaTypes.ITEM_STACK, item.getDefaultInstance(), "Modular Router Module Augment");
            }
        }
    }
}
