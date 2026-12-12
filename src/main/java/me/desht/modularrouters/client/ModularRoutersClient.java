package me.desht.modularrouters.client;

import com.mojang.blaze3d.platform.InputConstants;
import me.desht.modularrouters.client.gui.IMouseOverHelpProvider;
import me.desht.modularrouters.client.gui.ModularRouterScreen;
import me.desht.modularrouters.client.gui.filter.*;
import me.desht.modularrouters.client.gui.module.*;
import me.desht.modularrouters.client.model.ModelBakeEventHandler;
import me.desht.modularrouters.client.render.area.ModuleTargetRenderer;
import me.desht.modularrouters.client.render.blockentity.ModularRouterBER;
import me.desht.modularrouters.core.ModBlockEntities;
import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.core.ModMenuTypes;
import me.desht.modularrouters.event.ClientEventHandler;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule.DistributorSettings;
import me.desht.modularrouters.verification.VerificationClientAutomation;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static me.desht.modularrouters.util.MiscUtil.RL;

public class ModularRoutersClient implements ClientModInitializer {
    public static KeyMapping keybindConfigure;
    public static KeyMapping keybindModuleInfo;

    @Override
    public void onInitializeClient() {
        ClientNetworkHandler.register();
        VerificationClientAutomation.register();
        ModelBakeEventHandler.init();
        registerRenderers();
        registerKeyBindings();
        registerScreens();
        registerItemModelOverrides();
        ClientEventHandler.init();
        ModuleTargetRenderer.init();
        ColorHandlers.registerItemColorHandlers();
        ColorHandlers.registerBlockColorHandlers();

        FilterScreenFactory.registerGuiHandler(ModItems.INSPECTION_FILTER.get(), InspectionFilterScreen::new);
        FilterScreenFactory.registerGuiHandler(ModItems.REGEX_FILTER.get(), RegexFilterScreen::new);

        ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof IMouseOverHelpProvider) {
                ScreenEvents.afterRender(screen).register((screen1, graphics, mouseX, mouseY, tickDelta) -> {
                    if (screen1 instanceof IMouseOverHelpProvider provider) {
                        provider.getMouseOverHelp().onMouseOver(graphics, mouseX, mouseY);
                    }
                });
            }
        });
    }

    private void registerRenderers() {
        BlockEntityRendererRegistry.register(ModBlockEntities.MODULAR_ROUTER.get(), ModularRouterBER::new);
    }

    private void registerKeyBindings() {
        keybindConfigure = new KeyMapping("key.modularrouters.configure", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_C, "key.modularrouters.category");
        keybindModuleInfo = new KeyMapping("key.modularrouters.moduleInfo", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_I, "key.modularrouters.category");

        KeyBindingHelper.registerKeyBinding(keybindConfigure);
        KeyBindingHelper.registerKeyBinding(keybindModuleInfo);
    }

    private void registerScreens() {
        MenuScreens.register(ModMenuTypes.ROUTER_MENU.get(), ModularRouterScreen::new);

        MenuScreens.register(ModMenuTypes.BASE_MODULE_MENU.get(), ModuleScreen::new);
        MenuScreens.register(ModMenuTypes.ACTIVATOR_MENU.get(), ActivatorModuleScreen::new);
        MenuScreens.register(ModMenuTypes.BREAKER_MENU.get(), BreakerModuleScreen::new);
        MenuScreens.register(ModMenuTypes.DETECTOR_MENU.get(), DetectorModuleScreen::new);
        MenuScreens.register(ModMenuTypes.ENERGY_DISTRIBUTOR_MENU.get(), EnergyDistributorModuleScreen::new);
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

    private static void registerItemModelOverrides() {
        for (var ro : List.of(ModItems.DISTRIBUTOR_MODULE, ModItems.ENERGY_DISTRIBUTOR_MODULE)) {
            ItemProperties.register(ro.get(), RL("mode"), (stack, world, entity, n) -> {
                if (entity != null) {
                    return stack.getOrDefault(ModDataComponents.DISTRIBUTOR_SETTINGS.get(), DistributorSettings.DEFAULT).isPulling() ? 1f : 0f;
                }
                return 0f;
            });
        }
    }
}
