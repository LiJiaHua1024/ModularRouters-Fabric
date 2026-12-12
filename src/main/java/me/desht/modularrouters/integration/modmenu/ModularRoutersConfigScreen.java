package me.desht.modularrouters.integration.modmenu;

import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.porting.config.ModConfigSpec;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

class ModularRoutersConfigScreen extends Screen {
    private final Screen parent;

    ModularRoutersConfigScreen(Screen parent) {
        super(Component.literal("Modular Routers"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 110;
        int y = 70;
        y = addBoolean(x, y, "Always show module settings",
                () -> ConfigHolder.client.misc.alwaysShowModuleSettings,
                (value, setting) -> setting.set(value));
        y = addBoolean(x, y, "Tint module GUI backgrounds",
                () -> ConfigHolder.client.misc.moduleGuiBackgroundTint,
                (value, setting) -> setting.set(value));
        y = addBoolean(x, y, "Render flying items",
                () -> ConfigHolder.client.misc.renderFlyingItems,
                (value, setting) -> setting.set(value));
        addBoolean(x, y, "Highlight camouflaged routers",
                () -> ConfigHolder.client.misc.heldRouterShowsCamoRouters,
                (value, setting) -> setting.set(value));

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 75, height - 38, 150, 20).build());
    }

    private int addBoolean(int x, int y, String label, Supplier<ModConfigSpec.BooleanValue> supplier,
                           BiConsumer<Boolean, ModConfigSpec.BooleanValue> setter) {
        ModConfigSpec.BooleanValue setting = supplier.get();
        addRenderableWidget(Button.builder(Component.literal(label + ": " + onOff(setting.get())), button -> {
                    boolean newValue = !setting.get();
                    setter.accept(newValue, setting);
                    ConfigHolder.saveClient();
                    button.setMessage(Component.literal(label + ": " + onOff(newValue)));
                })
                .bounds(x, y, 220, 20).build());
        return y + 24;
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }
}
