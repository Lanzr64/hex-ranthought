package com.lanzr.hexranthought.client;

import com.lanzr.hexranthought.items.KatanaItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

final class KatanaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    KatanaLayer(PlayerRenderer renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float walkTime, float walkAmount, float partialTick, float age, float headYaw, float headPitch) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof KatanaItem) || player.isSpectator()) return;

        float side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        PoseStack belt = new PoseStack();
        getParentModel().body.translateAndRotate(belt);
        belt.translate(side * 0.28F, 0.65F, -0.05F);
        belt.mulPose(Axis.ZP.rotationDegrees(side * -44));
        belt.mulPose(Axis.XP.rotationDegrees(19));
        KatanaClient.renderPart(KatanaClient.SCABBARD, stack, pose, belt, buffers, light);

        PoseStack hand = new PoseStack();
        getParentModel().translateToHand(player.getMainArm(), hand);
        hand.translate(0, 0.57F, -0.04F);
        hand.mulPose(Axis.XP.rotationDegrees(210));
        hand.mulPose(Axis.ZP.rotationDegrees(side * 28));
        float withdrawal = KatanaClient.withdrawal(player, stack, partialTick);
        KatanaClient.renderPart(KatanaClient.BLADE, stack, pose,
                KatanaClient.bladePose(belt, hand, withdrawal), buffers, light);
    }
}
