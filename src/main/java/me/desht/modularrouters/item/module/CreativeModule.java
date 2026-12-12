package me.desht.modularrouters.item.module;

import me.desht.modularrouters.util.TintColor;
import me.desht.modularrouters.util.MiscUtil;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.logic.compiled.CompiledCreativeModule;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import static me.desht.modularrouters.util.MiscUtil.xlate;

public class CreativeModule extends ModuleItem {
    private static final TintColor TINT_COLOR = new TintColor(187, 38, 185);

    public CreativeModule() {
        super(ModItems.moduleProps(), CompiledCreativeModule::new);
    }

    @Override
    public TintColor getItemTint() {
        return TINT_COLOR;
    }

    @Override
    public boolean isDirectional() {
        return false;
    }

    @Override
    public int getEnergyCost(ItemStack stack) {
        return 0;
    }

    @Override
    protected MutableComponent itemListHeader(ItemStack itemstack) {
        return xlate("modularrouters.itemText.misc.itemList");
    }
}
