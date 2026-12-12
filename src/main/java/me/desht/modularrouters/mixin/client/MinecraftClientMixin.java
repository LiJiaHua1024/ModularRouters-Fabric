package me.desht.modularrouters.mixin.client;

import me.desht.modularrouters.item.module.ModuleItem;
import me.desht.modularrouters.network.messages.ValidateModuleMessage;
import me.desht.modularrouters.porting.network.PacketDistributor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import me.desht.modularrouters.client.ClientPacketDistributor;

@Mixin(Minecraft.class)
public class MinecraftClientMixin {
    @Inject(method = "startAttack", at = @At("HEAD"))
    private void modularrouters$validateModuleOnAirSwing(CallbackInfoReturnable<Boolean> cir) {
        Minecraft minecraft = (Minecraft) (Object) this;
        if (minecraft.player != null && minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.MISS) {
            for (InteractionHand hand : InteractionHand.values()) {
                if (minecraft.player.getItemInHand(hand).getItem() instanceof ModuleItem) {
                    ClientPacketDistributor.sendToServer(new ValidateModuleMessage(hand));
                    break;
                }
            }
        }
    }
}
