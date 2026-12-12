package me.desht.modularrouters.verification;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import net.fabricmc.loader.api.FabricLoader;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@WailaPlugin
public class VerificationJadeIntegration implements IWailaPlugin {
    private static final Path TOOLTIP_FILE = FabricLoader.getInstance().getGameDir().getParent()
            .resolve("verification").resolve("jade_router_tooltip.txt");
    private static boolean written;

    @Override
    public void register(IWailaCommonRegistration registration) {
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        if (!VerificationClientAutomation.enabled()) return;
        try {
            Files.deleteIfExists(TOOLTIP_FILE);
        } catch (IOException ignored) {
        }
        registration.addTooltipCollectedCallback((box, accessor) -> {
            if (written || !(accessor instanceof BlockAccessor blockAccessor)
                    || !(blockAccessor.getBlockEntity() instanceof ModularRouterBlockEntity)) {
                return;
            }
            String message = box.getTooltip().getMessage();
            try {
                Files.createDirectories(TOOLTIP_FILE.getParent());
                Files.writeString(TOOLTIP_FILE, message, StandardCharsets.UTF_8);
                written = true;
                ModularRouters.LOGGER.info("[MR_VERIFY] captured Jade router tooltip: {}", message.replace('\n', '|'));
            } catch (IOException e) {
                ModularRouters.LOGGER.warn("[MR_VERIFY] could not write Jade tooltip capture", e);
            }
        });
    }
}
