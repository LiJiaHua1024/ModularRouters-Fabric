package me.desht.modularrouters.client;

import me.desht.modularrouters.event.ClientEventHandler;
import me.desht.modularrouters.util.Scheduler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class ModularRoutersClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientSetup.init();
        ColorHandlers.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientEventHandler.onClientTickEnd();
            if (Scheduler.client() != null) {
                Scheduler.client().onTick();
            }
        });
    }
}
