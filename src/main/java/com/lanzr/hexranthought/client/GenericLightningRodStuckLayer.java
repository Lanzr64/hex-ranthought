package com.lanzr.hexranthought.client;

import com.lanzr.hexranthought.entities.LightningRodStuck;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;

import java.util.List;

/** Places rods on random model cubes for non-player living models. */
public final class GenericLightningRodStuckLayer<T extends LivingEntity, M extends EntityModel<T>>
        extends RenderLayer<T, M> {
    private static final ItemStack ROD = new ItemStack(Items.LIGHTNING_ROD);
    private final ItemRenderer itemRenderer;

    public GenericLightningRodStuckLayer(EntityRendererProvider.Context context, LivingEntityRenderer<T, M> parent) {
        super(parent);
        itemRenderer = context.getItemRenderer();
    }

    @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity,
                                 float limbSwing, float limbSwingAmount, float partialTick,
                                 float ageInTicks, float netHeadYaw, float headPitch) {
        int count = ((LightningRodStuck) entity).hex_ranthought$getStuckRodCount();
        if (count <= 0) return;
        RandomSource random = RandomSource.create(entity.getId());
        List<ModelPart> parts = modelParts(getParentModel());
        for (int i = 0; i < count; i++) {
            pose.pushPose();
            float x;
            float y;
            float z;
            if (parts.isEmpty()) {
                pose.translate(0.0f, 0.75f, 0.0f);
                x = random.nextFloat() * 2.0f - 1.0f;
                y = random.nextFloat() * 2.0f - 1.0f;
                z = random.nextFloat() * 2.0f - 1.0f;
            } else {
                ModelPart part = parts.get(random.nextInt(parts.size()));
                ModelPart.Cube cube = part.getRandomCube(random);
                part.translateAndRotate(pose);
                float rx = random.nextFloat();
                float ry = random.nextFloat();
                float rz = random.nextFloat();
                pose.translate(Mth.lerp(rx, cube.minX, cube.maxX) / 16.0f,
                        Mth.lerp(ry, cube.minY, cube.maxY) / 16.0f,
                        Mth.lerp(rz, cube.minZ, cube.maxZ) / 16.0f);
                x = 1.0f - rx * 2.0f;
                y = 1.0f - ry * 2.0f;
                z = 1.0f - rz * 2.0f;
            }
            pose.translate(x * 0.15f, y * 0.15f, z * 0.15f);
            pose.mulPose(new Quaternionf().rotationTo(0.0f, 1.0f, 0.0f, x, y, z));
            pose.scale(0.7f, 0.7f, 0.7f);
            itemRenderer.renderStatic(ROD, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                    pose, buffers, entity.level(), entity.getId());
            pose.popPose();
        }
    }

    private static List<ModelPart> modelParts(EntityModel<?> model) {
        if (model instanceof HumanoidModel<?> humanoid)
            return List.of(humanoid.head, humanoid.body, humanoid.rightArm,
                            humanoid.leftArm, humanoid.rightLeg, humanoid.leftLeg)
                    .stream().filter(part -> !part.isEmpty()).toList();
        if (model instanceof HierarchicalModel<?> hierarchical)
            return hierarchical.root().getAllParts().filter(part -> !part.isEmpty()).toList();
        return List.of();
    }
}
