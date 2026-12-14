package me.desht.modularrouters.network;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.integration.XPCollection.XPCollectionType;
import me.desht.modularrouters.item.module.FlingerModule;
import me.desht.modularrouters.item.module.FluidModule1;
import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.logic.RouterRedstoneBehaviour;
import me.desht.modularrouters.logic.compiled.CompiledActivatorModule;
import me.desht.modularrouters.logic.compiled.CompiledBreakerModule;
import me.desht.modularrouters.logic.compiled.CompiledDetectorModule;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule;
import me.desht.modularrouters.logic.compiled.CompiledFlingerModule;
import me.desht.modularrouters.logic.compiled.CompiledFluidModule1;
import me.desht.modularrouters.logic.compiled.CompiledPlayerModule;
import me.desht.modularrouters.logic.compiled.CompiledVacuumModule;
import me.desht.modularrouters.util.MFLocator;
import me.desht.modularrouters.util.ModuleHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import me.desht.modularrouters.porting.network.NetworkEvent;

import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Received on: SERVER
 *
 * Sent by client when a player updates a module's settings via its GUI.
 */
public class ModuleSettingsMessage {
    private static final Set<String> BOOLEAN_KEYS = Set.of(
            ModuleItem.ModuleFlags.BLACKLIST.getName(),
            ModuleItem.ModuleFlags.IGNORE_DAMAGE.getName(),
            ModuleItem.ModuleFlags.IGNORE_NBT.getName(),
            ModuleItem.ModuleFlags.IGNORE_TAGS.getName(),
            ModuleHelper.NBT_MATCH_ALL,
            CompiledVacuumModule.NBT_AUTO_EJECT,
            CompiledActivatorModule.NBT_SNEAKING,
            CompiledDetectorModule.NBT_STRONG_SIGNAL,
            CompiledFluidModule1.NBT_FORCE_EMPTY,
            CompiledFluidModule1.NBT_REGULATE_ABSOLUTE,
            CompiledDistributorModule.NBT_PULLING
    );
    private static final Set<String> INT_KEYS = Set.of(
            ModuleHelper.NBT_REGULATOR_AMOUNT,
            CompiledBreakerModule.NBT_MATCH_TYPE,
            CompiledVacuumModule.NBT_XP_FLUID_TYPE,
            CompiledActivatorModule.NBT_ACTION_TYPE,
            CompiledActivatorModule.NBT_LOOK_DIRECTION,
            CompiledActivatorModule.NBT_ENTITY_MODE,
            CompiledPlayerModule.NBT_OPERATION,
            CompiledPlayerModule.NBT_SECTION,
            CompiledFluidModule1.NBT_MAX_TRANSFER,
            CompiledDistributorModule.NBT_STRATEGY
    );
    private static final Set<String> BYTE_KEYS = Set.of(
            ModuleHelper.NBT_REDSTONE_MODE,
            CompiledFluidModule1.NBT_FLUID_DIRECTION,
            CompiledDetectorModule.NBT_SIGNAL_LEVEL
    );
    private static final Set<String> FLOAT_KEYS = Set.of(
            CompiledFlingerModule.NBT_SPEED,
            CompiledFlingerModule.NBT_PITCH,
            CompiledFlingerModule.NBT_YAW
    );
    private static final Set<String> STRING_KEYS = Set.of(
            ModuleHelper.NBT_TERMINATION,
            ModuleHelper.NBT_DIRECTION
    );

    private final MFLocator locator;
    private final CompoundTag payload;

    ModuleSettingsMessage(FriendlyByteBuf buf) {
        locator = MFLocator.fromBuffer(buf);
        payload = buf.readNbt();
    }

    public ModuleSettingsMessage(MFLocator locator, CompoundTag payload) {
        this.locator = locator;
        this.payload = payload;
    }

    public void toBytes(FriendlyByteBuf buf) {
        locator.writeBuf(buf);
        buf.writeNbt(payload);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                return;
            }
            if (payload == null) {
                warn(player, "missing payload");
                return;
            }
            if (!(player.containerMenu instanceof ModuleMenu menu) || !menu.getLocator().equals(locator)) {
                warn(player, "player does not have the matching module GUI open");
                return;
            }

            Optional<ModularRouterBlockEntity> routerOpt = locator.getRouter(player.getCommandSenderWorld());
            if (locator.routerPos != null) {
                if (!player.getCommandSenderWorld().isLoaded(locator.routerPos)) {
                    warn(player, "router position is not loaded");
                    return;
                }
                if (routerOpt.isEmpty()) {
                    warn(player, "router not found");
                    return;
                }
                ModularRouterBlockEntity router = routerOpt.get();
                if (!router.canPlayerAccess(player)) {
                    warn(player, "router access denied");
                    return;
                }
                if (locator.routerSlot < 0 || locator.routerSlot >= router.getModules().getSlots()) {
                    warn(player, "module slot out of range");
                    return;
                }
            }

            ItemStack moduleStack = locator.getModuleStack(player);
            if (!(moduleStack.getItem() instanceof ModuleItem)) {
                warn(player, "expected module not found @ " + locator);
                return;
            }
            if (!hasValidKeysAndTypes(payload)) {
                warn(player, "payload contains a non-settings key or wrong value type");
                return;
            }

            CompoundTag compound = ModuleHelper.validateNBTForWriting(moduleStack);
            writeSanitizedSettings(moduleStack, payload, compound);
            routerOpt.ifPresent(router -> router.recompileNeeded(ModularRouterBlockEntity.COMPILE_MODULES));
        });

        ctx.get().setPacketHandled(true);
    }

    private static void warn(ServerPlayer player, String reason) {
        ModularRouters.LOGGER.warn("ignoring ModuleSettingsMessage for {} - {}", player.getGameProfile().getName(), reason);
    }

    private static boolean hasValidKeysAndTypes(CompoundTag payload) {
        for (String key : payload.getAllKeys()) {
            if (BOOLEAN_KEYS.contains(key) || BYTE_KEYS.contains(key)) {
                if (!payload.contains(key, Tag.TAG_BYTE)) return false;
            } else if (INT_KEYS.contains(key)) {
                if (!payload.contains(key, Tag.TAG_INT)) return false;
            } else if (FLOAT_KEYS.contains(key)) {
                if (!payload.contains(key, Tag.TAG_FLOAT)) return false;
            } else if (STRING_KEYS.contains(key)) {
                if (!payload.contains(key, Tag.TAG_STRING)) return false;
            } else {
                return false;
            }
        }
        return true;
    }

    private static void writeSanitizedSettings(ItemStack moduleStack, CompoundTag payload, CompoundTag compound) {
        for (ModuleItem.ModuleFlags flag : ModuleItem.ModuleFlags.values()) {
            copyBoolean(payload, compound, flag.getName());
        }
        copyEnumName(payload, compound, ModuleHelper.NBT_TERMINATION, ModuleItem.Termination.class, ModuleItem.Termination.NONE);
        copyEnumName(payload, compound, ModuleHelper.NBT_DIRECTION, ModuleItem.RelativeDirection.class, ModuleItem.RelativeDirection.NONE);
        copyByteOrdinal(payload, compound, ModuleHelper.NBT_REDSTONE_MODE, RouterRedstoneBehaviour.values().length);
        copyBoolean(payload, compound, ModuleHelper.NBT_MATCH_ALL);

        if (payload.contains(ModuleHelper.NBT_REGULATOR_AMOUNT)) {
            int regulatorMax = getRegulatorMax(moduleStack, payload);
            compound.putInt(ModuleHelper.NBT_REGULATOR_AMOUNT, clamp(payload.getInt(ModuleHelper.NBT_REGULATOR_AMOUNT), 0, regulatorMax));
        }

        copyIntOrdinal(payload, compound, CompiledBreakerModule.NBT_MATCH_TYPE, CompiledBreakerModule.MatchType.values().length);
        copyIntOrdinal(payload, compound, CompiledVacuumModule.NBT_XP_FLUID_TYPE, XPCollectionType.values().length);
        copyBoolean(payload, compound, CompiledVacuumModule.NBT_AUTO_EJECT);

        copyIntOrdinal(payload, compound, CompiledActivatorModule.NBT_ACTION_TYPE, CompiledActivatorModule.ActionType.values().length);
        copyIntOrdinal(payload, compound, CompiledActivatorModule.NBT_LOOK_DIRECTION, CompiledActivatorModule.LookDirection.values().length);
        copyIntOrdinal(payload, compound, CompiledActivatorModule.NBT_ENTITY_MODE, CompiledActivatorModule.EntityMode.values().length);
        copyBoolean(payload, compound, CompiledActivatorModule.NBT_SNEAKING);

        copyIntOrdinal(payload, compound, CompiledPlayerModule.NBT_OPERATION, CompiledPlayerModule.Operation.values().length);
        copyIntOrdinal(payload, compound, CompiledPlayerModule.NBT_SECTION, CompiledPlayerModule.Section.values().length);

        if (payload.contains(CompiledDetectorModule.NBT_SIGNAL_LEVEL)) {
            compound.putByte(CompiledDetectorModule.NBT_SIGNAL_LEVEL, (byte) clamp(payload.getByte(CompiledDetectorModule.NBT_SIGNAL_LEVEL), 0, 15));
        }
        copyBoolean(payload, compound, CompiledDetectorModule.NBT_STRONG_SIGNAL);

        if (payload.contains(CompiledFluidModule1.NBT_MAX_TRANSFER)) {
            int maxTransferLimit = (int) Math.min(Integer.MAX_VALUE,
                    (long) ConfigHolder.common.router.baseTickRate.get() * ConfigHolder.common.router.fluidMaxTransferRate.get());
            compound.putInt(CompiledFluidModule1.NBT_MAX_TRANSFER, clamp(payload.getInt(CompiledFluidModule1.NBT_MAX_TRANSFER), 0, maxTransferLimit));
        }
        copyByteOrdinal(payload, compound, CompiledFluidModule1.NBT_FLUID_DIRECTION, FluidModule1.FluidDirection.values().length);
        copyBoolean(payload, compound, CompiledFluidModule1.NBT_FORCE_EMPTY);
        copyBoolean(payload, compound, CompiledFluidModule1.NBT_REGULATE_ABSOLUTE);

        copyIntOrdinal(payload, compound, CompiledDistributorModule.NBT_STRATEGY, CompiledDistributorModule.DistributionStrategy.values().length);
        copyBoolean(payload, compound, CompiledDistributorModule.NBT_PULLING);

        copyFloat(payload, compound, CompiledFlingerModule.NBT_SPEED, FlingerModule.MIN_SPEED, FlingerModule.MAX_SPEED);
        copyFloat(payload, compound, CompiledFlingerModule.NBT_PITCH, FlingerModule.MIN_PITCH, FlingerModule.MAX_PITCH);
        copyFloat(payload, compound, CompiledFlingerModule.NBT_YAW, FlingerModule.MIN_YAW, FlingerModule.MAX_YAW);
    }

    private static int getRegulatorMax(ItemStack moduleStack, CompoundTag payload) {
        if (!(moduleStack.getItem() instanceof ModuleItem module && module.isFluidModule())) {
            return 64;
        }
        boolean regulateAbsolute = payload.contains(CompiledFluidModule1.NBT_REGULATE_ABSOLUTE)
                ? payload.getBoolean(CompiledFluidModule1.NBT_REGULATE_ABSOLUTE)
                : ModuleHelper.validateNBT(moduleStack).getBoolean(CompiledFluidModule1.NBT_REGULATE_ABSOLUTE);
        return regulateAbsolute ? Integer.MAX_VALUE : 100;
    }

    private static void copyBoolean(CompoundTag payload, CompoundTag compound, String key) {
        if (payload.contains(key)) {
            compound.putBoolean(key, payload.getBoolean(key));
        }
    }

    private static void copyIntOrdinal(CompoundTag payload, CompoundTag compound, String key, int enumSize) {
        if (payload.contains(key)) {
            compound.putInt(key, clamp(payload.getInt(key), 0, enumSize - 1));
        }
    }

    private static void copyByteOrdinal(CompoundTag payload, CompoundTag compound, String key, int enumSize) {
        if (payload.contains(key)) {
            compound.putByte(key, (byte) clamp(payload.getByte(key), 0, enumSize - 1));
        }
    }

    private static void copyFloat(CompoundTag payload, CompoundTag compound, String key, float min, float max) {
        if (payload.contains(key)) {
            compound.putFloat(key, clampFinite(payload.getFloat(key), min, max));
        }
    }

    private static <E extends Enum<E>> void copyEnumName(CompoundTag payload, CompoundTag compound, String key, Class<E> enumClass, E fallback) {
        if (!payload.contains(key)) {
            return;
        }
        E value;
        try {
            value = Enum.valueOf(enumClass, payload.getString(key));
        } catch (IllegalArgumentException e) {
            value = fallback;
        }
        compound.putString(key, value.name());
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clampFinite(float value, float min, float max) {
        return !Float.isFinite(value) ? min : Math.max(min, Math.min(max, value));
    }
}
