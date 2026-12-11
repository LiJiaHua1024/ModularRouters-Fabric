package me.desht.modularrouters.porting.event;

import me.desht.modularrouters.porting.bus.Event;
import net.minecraft.world.entity.player.Player;

public abstract class PlayerEvent extends Event {
    private final Player entity;

    protected PlayerEvent(Player entity) {
        this.entity = entity;
    }

    public Player getEntity() {
        return entity;
    }

    public static class PlayerLoggedInEvent extends PlayerEvent {
        public PlayerLoggedInEvent(Player entity) {
            super(entity);
        }
    }

    public static class PlayerLoggedOutEvent extends PlayerEvent {
        public PlayerLoggedOutEvent(Player entity) {
            super(entity);
        }
    }
}
