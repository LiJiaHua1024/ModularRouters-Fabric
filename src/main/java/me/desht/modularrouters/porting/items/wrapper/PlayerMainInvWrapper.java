package me.desht.modularrouters.porting.items.wrapper;

import net.minecraft.world.entity.player.Inventory;

public class PlayerMainInvWrapper extends RangedWrapper {
    public PlayerMainInvWrapper(Inventory inv) {
        super(new InvWrapper(inv), 0, inv.items.size());
    }
}
