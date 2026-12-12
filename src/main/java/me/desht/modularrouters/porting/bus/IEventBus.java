package me.desht.modularrouters.porting.bus;

@FunctionalInterface
public interface IEventBus {
    <T extends Event> T post(T event);
}
