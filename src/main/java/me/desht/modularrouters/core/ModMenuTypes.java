package me.desht.modularrouters.core;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.container.*;
import me.desht.modularrouters.porting.registries.DeferredRegister;
import me.desht.modularrouters.util.MFLocator;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import java.util.function.Supplier;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ModularRouters.MODID);

    public static final Supplier<MenuType<RouterMenu>> ROUTER_MENU
            = MENUS.register("modular_router", () -> blockPosMenu(RouterMenu::new));

    public static final Supplier<MenuType<ModuleMenu>> BASE_MODULE_MENU
            = MENUS.register("module_basic", () -> locatorMenu(ModuleMenuFactories::createBaseMenu));
    public static final Supplier<MenuType<ModuleMenu>> ACTIVATOR_MENU
            = MENUS.register("module_activator", () -> locatorMenu(ModuleMenuFactories::createActivatorMenu));
    public static final Supplier<MenuType<ModuleMenu>> BREAKER_MENU
            = MENUS.register("module_breaker", () -> locatorMenu(ModuleMenuFactories::createBreakerMenu));
    public static final Supplier<MenuType<ModuleMenu>> DETECTOR_MENU
            = MENUS.register("module_detector", () -> locatorMenu(ModuleMenuFactories::createDetectorMenu));
    public static final Supplier<MenuType<ModuleMenu>> DISTRIBUTOR_MENU
            = MENUS.register("module_distributor", () -> locatorMenu(ModuleMenuFactories::createDistributorMenu));
    public static final Supplier<MenuType<ModuleMenu>> ENERGY_DISTRIBUTOR_MENU
            = MENUS.register("moduleenergy_distributor", () -> locatorMenu(ModuleMenuFactories::createEnergyDistributorMenu));
    public static final Supplier<MenuType<Extruder2ModuleMenu>> EXTRUDER2_MENU
            = MENUS.register("module_extruder_2", () -> locatorMenu((windowId, inv, locator) -> new Extruder2ModuleMenu(windowId, inv, locator)));
    public static final Supplier<MenuType<ModuleMenu>> FLINGER_MENU
            = MENUS.register("module_flinger", () -> locatorMenu(ModuleMenuFactories::createFlingerMenu));
    public static final Supplier<MenuType<ModuleMenu>> FLUID_MENU
            = MENUS.register("module_fluid", () -> locatorMenu(ModuleMenuFactories::createFluidMenu));
    public static final Supplier<MenuType<ModuleMenu>> PLAYER_MENU
            = MENUS.register("module_player", () -> locatorMenu(ModuleMenuFactories::createPlayerMenu));
    public static final Supplier<MenuType<ModuleMenu>> VACUUM_MENU
            = MENUS.register("module_vacuum", () -> locatorMenu(ModuleMenuFactories::createVacuumMenu));

    public static final Supplier<MenuType<BulkItemFilterMenu>> BULK_FILTER_MENU
            = MENUS.register("bulk_item_filter", () -> locatorMenu(BulkItemFilterMenu::new));
    public static final Supplier<MenuType<ModFilterMenu>> MOD_FILTER_MENU
            = MENUS.register("mod_filter", () -> locatorMenu(ModFilterMenu::new));
    public static final Supplier<MenuType<TagFilterMenu>> TAG_FILTER_MENU
            = MENUS.register("tag_filter", () -> locatorMenu(TagFilterMenu::new));

    private static <C extends AbstractContainerMenu> MenuType<C> locatorMenu(LocatorFactory<C> factory) {
        return new ExtendedScreenHandlerType<>(factory::create, locatorCodec());
    }

    private static <C extends AbstractContainerMenu> MenuType<C> blockPosMenu(BlockPosFactory<C> factory) {
        return new ExtendedScreenHandlerType<>(factory::create, blockPosCodec());
    }

    @FunctionalInterface
    private interface LocatorFactory<C extends AbstractContainerMenu> {
        C create(int windowId, Inventory inv, MFLocator locator);
    }

    @FunctionalInterface
    private interface BlockPosFactory<C extends AbstractContainerMenu> {
        C create(int windowId, Inventory inv, BlockPos pos);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static StreamCodec<RegistryFriendlyByteBuf, MFLocator> locatorCodec() {
        return (StreamCodec) MFLocator.STREAM_CODEC;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static StreamCodec<RegistryFriendlyByteBuf, BlockPos> blockPosCodec() {
        return (StreamCodec) BlockPos.STREAM_CODEC;
    }
}
