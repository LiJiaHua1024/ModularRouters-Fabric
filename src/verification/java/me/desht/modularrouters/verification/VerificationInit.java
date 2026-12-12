package me.desht.modularrouters.verification;

import net.fabricmc.api.ModInitializer;

public final class VerificationInit implements ModInitializer {
    @Override
    public void onInitialize() {
        VerificationServerSetup.register();
    }
}
