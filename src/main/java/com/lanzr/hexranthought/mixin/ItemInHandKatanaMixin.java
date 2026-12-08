package com.lanzr.hexranthought.mixin;

import com.lanzr.hexranthought.items.KatanaItem;
import com.lanzr.hexranthought.client.KatanaClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandKatanaMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void hex_ranthought$useKatanaLayer(LivingEntity entity, ItemStack stack, ItemDisplayContext display,
                                             HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light,
                                             CallbackInfo info) {
        if (entity instanceof AbstractClientPlayer player && arm == entity.getMainArm()
                && stack.getItem() instanceof KatanaItem
                && KatanaClient.withdrawal(player, Minecraft.getInstance().getFrameTime()) < 1) info.cancel();
    }
}
