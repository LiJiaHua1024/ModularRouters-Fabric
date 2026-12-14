package me.desht.modularrouters.client;

import me.desht.modularrouters.client.gui.IMouseOverHelpProvider;
import me.desht.modularrouters.client.gui.MouseOverHelp;
import me.desht.modularrouters.client.gui.module.AbstractModuleScreen;
import me.desht.modularrouters.client.render.area.ModuleTargetRenderer;
import me.desht.modularrouters.event.ClientEventHandler;
import me.desht.modularrouters.integration.XPCollection;
import me.desht.modularrouters.util.Scheduler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

public class ModularRoutersClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientSetup.init();
        ColorHandlers.register();
        ClientEventHandler.register();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> XPCollection.detectXPTypes());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientEventHandler.onClientTickEnd();
            ModuleTargetRenderer.onClientTick(client);
            if (Scheduler.client() != null) {
                Scheduler.client().onTick();
            }
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ModuleTargetRenderer::onWorldRender);
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof AbstractModuleScreen moduleScreen) {
                moduleScreen.postInitGui();
            }
        });
        ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof IMouseOverHelpProvider) {
                ScreenEvents.afterRender(screen).register((screen1, graphics, mouseX, mouseY, tickDelta) -> {
                    if (screen1 instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> containerScreen) {
                        MouseOverHelp.drawMouseOver(containerScreen, graphics, mouseX, mouseY);
                    }
                });
            }
        });
    }
}
