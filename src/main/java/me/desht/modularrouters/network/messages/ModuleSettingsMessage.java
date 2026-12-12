package me.desht.modularrouters.network.messages;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.item.module.FlingerModule;
import me.desht.modularrouters.item.module.FluidModule1;
import me.desht.modularrouters.logic.compiled.CompiledDetectorModule;
import me.desht.modularrouters.logic.compiled.CompiledFlingerModule;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule;
import me.desht.modularrouters.logic.settings.ModuleSettings;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.util.MFLocator;
import me.desht.modularrouters.util.MiscUtil;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import me.desht.modularrouters.porting.network.handling.IPayloadContext;

import java.util.Set;

/**
 * Received on: SERVER
 * <p>
 * Sent by client when a player updates a module's settings via its GUI.
 */
public record ModuleSettingsMessage(MFLocator locator, DataComponentPatch patch) implements CustomPacketPayload {
    public static final Type<ModuleSettingsMessage> TYPE = new Type<>(MiscUtil.RL("module_settings"));

    private static final Set<DataComponentType<?>> ALLOWED_PATCH_COMPONENTS = Set.of(
            ModDataComponents.COMMON_MODULE_SETTINGS.get(),
            ModDataComponents.ACTIVATOR_SETTINGS.get(),
            ModDataComponents.BREAKER_SETTINGS.get(),
            ModDataComponents.DETECTOR_SETTINGS.get(),
            ModDataComponents.DISTRIBUTOR_SETTINGS.get(),
            ModDataComponents.FLINGER_SETTINGS.get(),
            ModDataComponents.FLUID_SETTINGS.get(),
            ModDataComponents.PLAYER_SETTINGS.get(),
            ModDataComponents.VACUUM_SETTINGS.get()
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ModuleSettingsMessage> STREAM_CODEC = StreamCodec.composite(
            MFLocator.STREAM_CODEC, ModuleSettingsMessage::locator,
            DataComponentPatch.STREAM_CODEC, ModuleSettingsMessage::patch,
            ModuleSettingsMessage::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleData(ModuleSettingsMessage message, IPayloadContext context) {
        Player player = context.player();
        if (!(player.containerMenu instanceof ModuleMenu menu) || !menu.getLocator().equals(message.locator())) {
            ModularRouters.LOGGER.warn("ignoring ModuleSettingsMessage for {} - player does not have the matching module GUI open", player.getGameProfile().getName());
            return;
        }

        MFLocator locator = message.locator();
        boolean routerAccessible = locator.getRouter(player.level())
                .map(router -> router.canPlayerAccess(player))
                .orElse(true);
        if (!routerAccessible) {
            ModularRouters.LOGGER.warn("ignoring ModuleSettingsMessage for {} - router access denied", player.getGameProfile().getName());
            return;
        }
        ItemStack moduleStack = locator.getModuleStack(player);

        if (message.patch().entrySet().stream().anyMatch(entry -> !ALLOWED_PATCH_COMPONENTS.contains(entry.getKey()))) {
            ModularRouters.LOGGER.warn("ignoring ModuleSettingsMessage for {} - patch contains a non-settings component", player.getGameProfile().getName());
            return;
        }

        if (moduleStack.getItem() instanceof ModuleItem && moduleStack.getComponents() instanceof PatchedDataComponentMap pdcm) {
            pdcm.applyPatch(message.patch);
            clampModuleSettings(moduleStack);
            locator.getRouter(player.level()).ifPresent(router -> router.recompileNeeded(ModularRouterBlockEntity.RecompileFlag.MODULES));
        } else {
            ModularRouters.LOGGER.warn("ignoring ModuleSettingsMessage for {} - expected module not found @ {}", player.getGameProfile().getName(), locator);
        }
    }

    private static void clampModuleSettings(ItemStack moduleStack) {
        CompiledFluidModule.FluidModuleSettings fluid = moduleStack.getOrDefault(ModDataComponents.FLUID_SETTINGS.get(), CompiledFluidModule.FluidModuleSettings.DEFAULT);
        int regulatorMax = moduleStack.getItem() instanceof FluidModule1 && fluid.regulateAbsolute()
                ? Integer.MAX_VALUE
                : moduleStack.getItem() instanceof FluidModule1 ? 100 : 64;
        ModuleSettings common = moduleStack.getOrDefault(ModDataComponents.COMMON_MODULE_SETTINGS.get(), ModuleSettings.DEFAULT);
        int regulatorAmount = clamp(common.regulatorAmount(), 0, regulatorMax);
        if (regulatorAmount != common.regulatorAmount()) {
            moduleStack.set(ModDataComponents.COMMON_MODULE_SETTINGS.get(), new ModuleSettings(
                    common.flags(), common.facing(), common.termination(), common.redstoneBehaviour(), regulatorAmount));
        }

        CompiledFlingerModule.FlingerSettings flinger = moduleStack.getOrDefault(ModDataComponents.FLINGER_SETTINGS.get(), CompiledFlingerModule.FlingerSettings.DEFAULT);
        float speed = clampFinite(flinger.speed(), FlingerModule.MIN_SPEED, FlingerModule.MAX_SPEED);
        float pitch = clampFinite(flinger.pitch(), FlingerModule.MIN_PITCH, FlingerModule.MAX_PITCH);
        float yaw = clampFinite(flinger.yaw(), FlingerModule.MIN_YAW, FlingerModule.MAX_YAW);
        if (speed != flinger.speed() || pitch != flinger.pitch() || yaw != flinger.yaw()) {
            moduleStack.set(ModDataComponents.FLINGER_SETTINGS.get(), new CompiledFlingerModule.FlingerSettings(speed, pitch, yaw));
        }

        CompiledDetectorModule.DetectorSettings detector = moduleStack.getOrDefault(ModDataComponents.DETECTOR_SETTINGS.get(), CompiledDetectorModule.DetectorSettings.DEFAULT);
        int signal = clamp(detector.signalLevel(), 0, 15);
        if (signal != detector.signalLevel()) {
            moduleStack.set(ModDataComponents.DETECTOR_SETTINGS.get(), new CompiledDetectorModule.DetectorSettings(signal, detector.strongSignal()));
        }

        int maxTransfer = clamp(fluid.maxTransfer(), 0,
                ConfigHolder.common.router.baseTickRate.get() * ConfigHolder.common.router.fluidMaxTransferRate.get());
        if (maxTransfer != fluid.maxTransfer()) {
            moduleStack.set(ModDataComponents.FLUID_SETTINGS.get(), new CompiledFluidModule.FluidModuleSettings(
                    maxTransfer, fluid.direction(), fluid.forceEmpty(), fluid.regulateAbsolute()));
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clampFinite(float value, float min, float max) {
        return !Float.isFinite(value) ? min : Math.max(min, Math.min(max, value));
    }
}
