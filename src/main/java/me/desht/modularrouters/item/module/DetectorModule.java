package me.desht.modularrouters.item.module;

import me.desht.modularrouters.util.TintColor;
import me.desht.modularrouters.util.MiscUtil;
import me.desht.modularrouters.config.ConfigHolder;
import me.desht.modularrouters.container.ModuleMenu;
import me.desht.modularrouters.core.ModDataComponents;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.core.ModMenuTypes;
import me.desht.modularrouters.logic.compiled.CompiledDetectorModule;
import me.desht.modularrouters.logic.compiled.CompiledDetectorModule.DetectorSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import static me.desht.modularrouters.util.MiscUtil.xlate;

public class DetectorModule extends ModuleItem {

    private static final TintColor TINT_COLOR = new TintColor(255, 255, 195);

    public DetectorModule() {
        super(ModItems.moduleProps()
                .component(ModDataComponents.DETECTOR_SETTINGS.get(), DetectorSettings.DEFAULT),
                CompiledDetectorModule::new);
    }

    public enum SignalType {
        NONE, WEAK, STRONG;

        public static SignalType getType(boolean strong) {
            return strong ? STRONG : WEAK;
        }
    }

    @Override
    public MenuType<? extends ModuleMenu> getMenuType() {
        return ModMenuTypes.DETECTOR_MENU.get();
    }

    @Override
    public void addSettingsInformation(ItemStack stack, List<Component> list) {
        super.addSettingsInformation(stack, list);

        DetectorSettings settings = stack.getOrDefault(ModDataComponents.DETECTOR_SETTINGS.get(), DetectorSettings.DEFAULT);
        list.add(xlate("modularrouters.itemText.misc.redstoneLevel",
                settings.signalLevel(),
                xlate("modularrouters.itemText.misc.strongSignal." + settings.strongSignal()).withStyle(ChatFormatting.AQUA)
        ).withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public int getEnergyCost(ItemStack stack) {
        return ConfigHolder.common.energyCosts.detectorModuleEnergyCost.get();
    }

    @Override
    public boolean isOmniDirectional() {
        return true;
    }

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }

}
