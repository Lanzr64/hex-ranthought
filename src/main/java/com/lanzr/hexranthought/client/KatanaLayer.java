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
import net.minecraft.world.item.ItemDisplayContext;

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
        float withdrawal = KatanaClient.withdrawal(player, partialTick);
        if (withdrawal == 1) return;

        PoseStack hand = new PoseStack();
        getParentModel().translateToHand(player.getMainArm(), hand);
        hand.mulPose(Axis.XP.rotationDegrees(-90));
        hand.mulPose(Axis.YP.rotationDegrees(180));
        hand.translate(side / 16, 0.125F, -0.625F);
        KatanaClient.applyItemTransform(hand, stack, player.getMainArm() == HumanoidArm.RIGHT
                ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                player.getMainArm());
        KatanaClient.renderPart(KatanaClient.BLADE, stack, pose,
                KatanaClient.bladePose(belt, hand, withdrawal), buffers, light);
    }
}
