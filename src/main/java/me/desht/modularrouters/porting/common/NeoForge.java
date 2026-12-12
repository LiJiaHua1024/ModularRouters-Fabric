package me.desht.modularrouters.porting.common;

import me.desht.modularrouters.porting.bus.SimpleEventBus;

/** Internal event-bus facade retained to keep upstream module logic structurally identical. */
public final class NeoForge {
    private NeoForge() {
    }

    public static final SimpleEventBus EVENT_BUS = new SimpleEventBus();
}
