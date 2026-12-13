package me.desht.modularrouters.client;

import com.mojang.blaze3d.platform.InputConstants;
import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.client.gui.ModularRouterScreen;
import me.desht.modularrouters.client.gui.filter.*;
import me.desht.modularrouters.client.gui.module.*;
import me.desht.modularrouters.client.render.blockentity.ModularRouterBER;
import me.desht.modularrouters.core.ModBlockEntities;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.core.ModMenuTypes;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.nbt.CompoundTag;
import org.lwjgl.glfw.GLFW;

import static me.desht.modularrouters.util.MiscUtil.RL;

public class ClientSetup {
    public static KeyMapping keybindConfigure;
    public static KeyMapping keybindModuleInfo;

    public static void init() {
        registerScreenFactories();
        registerItemModelOverrides();
        registerKeyBindings();
        BlockEntityRenderers.register(ModBlockEntities.MODULAR_ROUTER.get(), ModularRouterBER::new);

        FilterScreenFactory.registerGuiHandler(ModItems.INSPECTION_FILTER.get(), InspectionFilterScreen::new);
        FilterScreenFactory.registerGuiHandler(ModItems.REGEX_FILTER.get(), RegexFilterScreen::new);
    }

    private static void registerKeyBindings() {
        keybindConfigure = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.modularrouters.configure", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.modularrouters.category"));
        keybindModuleInfo = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.modularrouters.moduleInfo", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, "key.modularrouters.category"));
    }

    private static void registerItemModelOverrides() {
        ItemProperties.register(ModItems.DISTRIBUTOR_MODULE.get(), RL("mode"), (stack, world, entity, n) -> {
            if (entity != null) {
                CompoundTag compound = stack.getTagElement(ModularRouters.MODID);
                if (compound != null) {
                    return compound.getBoolean(CompiledDistributorModule.NBT_PULLING) ? 1f : 0f;
                }
            }
            return 0f;
        });
    }

    private static void registerScreenFactories() {
        MenuScreens.register(ModMenuTypes.ROUTER_MENU.get(), ModularRouterScreen::new);

        MenuScreens.register(ModMenuTypes.BASE_MODULE_MENU.get(), AbstractModuleScreen::new);
        MenuScreens.register(ModMenuTypes.ACTIVATOR_MENU.get(), ActivatorModuleScreen::new);
        MenuScreens.register(ModMenuTypes.BREAKER_MENU.get(), BreakerModuleScreen::new);
        MenuScreens.register(ModMenuTypes.DETECTOR_MENU.get(), DetectorModuleScreen::new);
        MenuScreens.register(ModMenuTypes.DISTRIBUTOR_MENU.get(), DistributorModuleScreen::new);
        MenuScreens.register(ModMenuTypes.EXTRUDER2_MENU.get(), ExtruderModule2Screen::new);
        MenuScreens.register(ModMenuTypes.FLINGER_MENU.get(), FlingerModuleScreen::new);
        MenuScreens.register(ModMenuTypes.FLUID_MENU.get(), FluidModuleScreen::new);
        MenuScreens.register(ModMenuTypes.PLAYER_MENU.get(), PlayerModuleScreen::new);
        MenuScreens.register(ModMenuTypes.VACUUM_MENU.get(), VacuumModuleScreen::new);

        MenuScreens.register(ModMenuTypes.BULK_FILTER_MENU.get(), BulkItemFilterScreen::new);
        MenuScreens.register(ModMenuTypes.MOD_FILTER_MENU.get(), ModFilterScreen::new);
        MenuScreens.register(ModMenuTypes.TAG_FILTER_MENU.get(), TagFilterScreen::new);
    }
}
