package com.lanzr.hexranthought.client;

import com.lanzr.hexranthought.entities.LightningRodStuck;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.StuckInBodyLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;

/** Uses vanilla's arrow placement on random body model parts, but draws lightning rods. */
public final class LightningRodStuckLayer<T extends LivingEntity, M extends PlayerModel<T>>
        extends StuckInBodyLayer<T, M> {
    private static final ItemStack ROD = new ItemStack(Items.LIGHTNING_ROD);
    private final ItemRenderer itemRenderer;

    public LightningRodStuckLayer(EntityRendererProvider.Context context, LivingEntityRenderer<T, M> parent) {
        super(parent);
        itemRenderer = context.getItemRenderer();
    }

    @Override protected int numStuck(T entity) {
        return ((LightningRodStuck) entity).hex_ranthought$getStuckRodCount();
    }

    @Override protected void renderStuckItem(PoseStack pose, MultiBufferSource buffers, int light,
                                             Entity entity, float x, float y, float z, float partialTick) {
        pose.pushPose();
        pose.translate(x * 0.15f, y * 0.15f, z * 0.15f);
        pose.mulPose(new Quaternionf().rotationTo(0.0f, 1.0f, 0.0f, x, y, z));
        pose.scale(0.7f, 0.7f, 0.7f);
        itemRenderer.renderStatic(ROD, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, entity.level(), entity.getId());
        pose.popPose();
    }
}
