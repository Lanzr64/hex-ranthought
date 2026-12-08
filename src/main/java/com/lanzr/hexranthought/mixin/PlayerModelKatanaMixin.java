package com.lanzr.hexranthought.mixin;

import com.lanzr.hexranthought.client.KatanaClient;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelKatanaMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void hex_ranthought$poseKatana(LivingEntity entity, float limbSwing, float limbSwingAmount, float age,
                                           float headYaw, float headPitch, CallbackInfo info) {
        if (entity instanceof AbstractClientPlayer player) {
            KatanaClient.posePlayer((PlayerModel<?>) (Object) this, player);
        }
    }
}
