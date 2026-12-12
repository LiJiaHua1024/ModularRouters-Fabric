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
        Pair<ClientConfig, ModConfigSpec> clientPair = new ModConfigSpec.Builder().configure(ClientConfig::new);
        client = clientPair.getLeft();
        configClientSpec = clientPair.getRight();

        Pair<CommonConfig, ModConfigSpec> commonPair = new ModConfigSpec.Builder().configure(CommonConfig::new);
        common = commonPair.getLeft();
        configCommonSpec = commonPair.getRight();

        Path configDir = FabricLoader.getInstance().getConfigDir();
        configCommonSpec.load(configDir.resolve("modularrouters-common.json"));
        configClientSpec.load(configDir.resolve("modularrouters-client.json"));
    }

    public static void save() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        configCommonSpec.save(configDir.resolve("modularrouters-common.json"));
        configClientSpec.save(configDir.resolve("modularrouters-client.json"));
    }

    public static void saveClient() {
        configClientSpec.save(FabricLoader.getInstance().getConfigDir().resolve("modularrouters-client.json"));
    }

    static void refreshClient() {
        // nothing for now
    }

    static void refreshCommon() {
        ModularRouters.clearDimensionBlacklist();
    }
}
