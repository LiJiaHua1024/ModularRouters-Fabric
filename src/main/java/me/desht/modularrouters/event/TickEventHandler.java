package me.desht.modularrouters.event;

public class TickEventHandler {
    public static long TickCounter = 0;

    public static void onServerTickEnd() {
        TickCounter++;
    }
}
