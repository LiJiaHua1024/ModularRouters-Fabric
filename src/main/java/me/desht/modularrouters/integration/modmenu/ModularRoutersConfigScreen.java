package me.desht.modularrouters.integration.modmenu;

import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.porting.config.ModConfigSpec;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

class ModularRoutersConfigScreen extends Screen {
    private final Screen parent;

    ModularRoutersConfigScreen(Screen parent) {
        super(Component.translatable("modularrouters.gui.config.mainTitle"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int buttonWidth = 280;
        int x = width / 2 - buttonWidth / 2;
        int y = 56;
        y = addBoolean(x, y, buttonWidth, "modularrouters.gui.config.alwaysShowSettings",
                () -> ConfigHolder.client.misc.alwaysShowModuleSettings);
        y = addBoolean(x, y, buttonWidth, "modularrouters.gui.config.moduleGuiBackgroundTint",
                () -> ConfigHolder.client.misc.moduleGuiBackgroundTint);
        y = addBoolean(x, y, buttonWidth, "modularrouters.gui.config.renderFlyingItems",
                () -> ConfigHolder.client.misc.renderFlyingItems);
        addBoolean(x, y, buttonWidth, "modularrouters.gui.config.heldRouterShowsCamoRouters",
                () -> ConfigHolder.client.misc.heldRouterShowsCamoRouters);

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 75, height - 38, 150, 20).build());
    }

    private int addBoolean(int x, int y, int buttonWidth, String translationKey,
                           Supplier<ModConfigSpec.BooleanValue> supplier) {
        ModConfigSpec.BooleanValue setting = supplier.get();
        addRenderableWidget(Button.builder(optionLabel(translationKey, setting.get()), button -> {
                    boolean newValue = !setting.get();
                    setting.set(newValue);
                    ConfigHolder.saveClient();
                    button.setMessage(optionLabel(translationKey, newValue));
                })
                .bounds(x, y, buttonWidth, 20).build());
        return y + 24;
    }

    private static Component optionLabel(String translationKey, boolean value) {
        return CommonComponents.optionStatus(Component.translatable(translationKey), value);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(font, title, width / 2, 24, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        ConfigHolder.saveClient();
        if (minecraft != null) minecraft.setScreen(parent);
    }
}
