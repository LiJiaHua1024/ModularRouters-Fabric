package me.desht.modularrouters.item.upgrade;

import me.desht.modularrouters.util.MiscUtil;
import me.desht.modularrouters.util.TintColor;
import me.desht.modularrouters.config.ConfigHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import me.desht.modularrouters.util.ClientHooks;

public class FluidUpgrade extends UpgradeItem {
    @Override
    public Object[] getExtraUsageParams() {
        return new Object[] { ConfigHolder.common.router.mBperFluidUpgrade.get() };
    }

    @Override
    public void addUsageInformation(ItemStack itemstack, List<Component> list) {
        super.addUsageInformation(itemstack, list);
        ClientHooks.getOpenItemRouter()
                .ifPresent(router -> list.add(MiscUtil.xlate("modularrouters.itemText.usage.item.fluidUpgradeRouter", router.getFluidTransferRate())));
    }

    @Override
    public TintColor getItemTint() {
        return new TintColor(84, 138, 255);
    }

    @Override
    public int getInstalledStackLimit() {
        return 35;
    }
}
