package me.desht.modularrouters.porting.bus;

public abstract class Event {
    private boolean canceled;

    boolean isCanceledInternal() {
        return canceled;
    }

    void setCanceledInternal(boolean canceled) {
        this.canceled = canceled;
    }
}
