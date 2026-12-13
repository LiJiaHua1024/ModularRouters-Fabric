package me.desht.modularrouters.config;

import me.desht.modularrouters.ModularRouters;
import me.desht.modularrouters.porting.config.ModConfigSpec;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.commons.lang3.tuple.Pair;

import java.nio.file.Path;

public class ConfigHolder {
    public static ClientConfig client;
    public static CommonConfig common;
    private static ModConfigSpec configCommonSpec;
    private static ModConfigSpec configClientSpec;

    public static void init() {
        final Pair<ClientConfig, ModConfigSpec> spec1 = new ModConfigSpec.Builder().configure(ClientConfig::new);
        client = spec1.getLeft();
        configClientSpec = spec1.getRight();

        final Pair<CommonConfig, ModConfigSpec> spec2 = new ModConfigSpec.Builder().configure(CommonConfig::new);
        common = spec2.getLeft();
        configCommonSpec = spec2.getRight();

        Path configDir = FabricLoader.getInstance().getConfigDir();
        configCommonSpec.load(configDir.resolve(ModularRouters.MODID + "-common.json"));
        configClientSpec.load(configDir.resolve(ModularRouters.MODID + "-client.json"));
        refreshCommon();
        refreshClient();
    }

    public static void save() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        configCommonSpec.save(configDir.resolve(ModularRouters.MODID + "-common.json"));
        configClientSpec.save(configDir.resolve(ModularRouters.MODID + "-client.json"));
    }

    public static void saveClient() {
        configClientSpec.save(FabricLoader.getInstance().getConfigDir().resolve(ModularRouters.MODID + "-client.json"));
    }

    static void refreshClient() {
        // nothing for now
    }

    static void refreshCommon() {
        ModularRouters.clearDimensionBlacklist();
    }
}
