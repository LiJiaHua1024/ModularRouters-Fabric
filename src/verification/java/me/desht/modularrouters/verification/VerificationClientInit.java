package me.desht.modularrouters.verification;

import net.fabricmc.api.ClientModInitializer;

public final class VerificationClientInit implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        VerificationClientAutomation.register();
    }
}
