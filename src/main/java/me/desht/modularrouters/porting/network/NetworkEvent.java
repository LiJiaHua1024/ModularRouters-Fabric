package me.desht.modularrouters.porting.network;

import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;

public class NetworkEvent {
    public static class Context {
        @Nullable
        private final ServerPlayer sender;
        private final Runnable enqueueExecutor;
        private boolean handled;

        public Context(@Nullable ServerPlayer sender, Runnable enqueueExecutor) {
            this.sender = sender;
            this.enqueueExecutor = enqueueExecutor;
        }

        public void enqueueWork(Runnable runnable) {
            if (enqueueExecutor != null) {
                enqueueExecutor.run();
            }
            runnable.run();
        }

        @Nullable
        public ServerPlayer getSender() {
            return sender;
        }

        public void setPacketHandled(boolean handled) {
            this.handled = handled;
        }

        public boolean getPacketHandled() {
            return handled;
        }
    }
}
