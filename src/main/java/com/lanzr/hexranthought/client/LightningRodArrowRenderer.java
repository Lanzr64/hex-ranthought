package com.lanzr.hexranthought.client;

import com.lanzr.hexranthought.entities.LightningRodArrow;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Renders the rod's upward-facing tip along the arrow's flight direction. */
public final class LightningRodArrowRenderer extends EntityRenderer<LightningRodArrow> {
    private static final ItemStack ROD = new ItemStack(Items.LIGHTNING_ROD);
    private final ItemRenderer itemRenderer;

    public LightningRodArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
        itemRenderer = context.getItemRenderer();
    }

    @Override public void render(LightningRodArrow arrow, float yaw, float partialTick,
                                 PoseStack pose, MultiBufferSource buffers, int light) {
        float pitch = Mth.lerp(partialTick, arrow.xRotO, arrow.getXRot());
        float heading = Mth.lerp(partialTick, arrow.yRotO, arrow.getYRot());
        Vec3 direction = Vec3.directionFromRotation(pitch, heading);

        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationTo(0.0f, 1.0f, 0.0f,
                (float) direction.x, (float) direction.y, (float) direction.z));
        itemRenderer.renderStatic(ROD, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, arrow.level(), arrow.getId());
        pose.popPose();
        super.render(arrow, yaw, partialTick, pose, buffers, light);
    }

    @Override public ResourceLocation getTextureLocation(LightningRodArrow arrow) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
