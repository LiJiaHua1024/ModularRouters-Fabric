package me.desht.modularrouters.porting.bus;

public interface ICancellableEvent {
    default boolean isCanceled() {
        return ((Event) this).isCanceledInternal();
    }

    default void setCanceled(boolean cancel) {
        ((Event) this).setCanceledInternal(cancel);
    }
}
