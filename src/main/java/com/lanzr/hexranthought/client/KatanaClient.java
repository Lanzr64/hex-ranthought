package com.lanzr.hexranthought.client;

import com.lanzr.hexranthought.HexRanthought;
import com.lanzr.hexranthought.items.KatanaCombat.Action;
import com.lanzr.hexranthought.items.KatanaItem;
import com.lanzr.hexranthought.mixin.ItemInHandRendererInvoker;
import com.lanzr.hexranthought.network.KatanaNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = HexRanthought.ID, value = Dist.CLIENT)
public final class KatanaClient {
    static final ResourceLocation BLADE = new ResourceLocation(HexRanthought.ID, "item/katana_blade");
    static final ResourceLocation SCABBARD = new ResourceLocation(HexRanthought.ID, "item/katana_scabbard");
    static final KeyMapping TOGGLE = new KeyMapping("key.hex_ranthought.katana", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "itemGroup.hex_ranthought.general");

    record Animation(Action action, long start, int slot) {
        boolean hasSettled(long tick, boolean drawn) {
            return tick - start >= action.duration && drawn == (action == Action.DRAW);
        }

        float withdrawal(long tick, float partialTick) {
            float progress = (float) Mth.smoothstep(Mth.clamp((tick - start + partialTick) / action.duration, 0, 1));
            return action == Action.DRAW ? progress : 1 - progress;
        }
    }

    private static final Map<AbstractClientPlayer, Animation> ANIMATIONS = new WeakHashMap<>();

    private KatanaClient() {}

    public static void play(int entityId, Action action, long start) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(entityId) instanceof AbstractClientPlayer player) {
            if (action == Action.IDLE) ANIMATIONS.remove(player);
            else ANIMATIONS.put(player, new Animation(action, start, selectedSlot(player)));
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var player = Minecraft.getInstance().player;
        Animation animation = player == null ? null : currentAnimation(player);
        while (TOGGLE.consumeClick()) {
            if (player != null && player.getMainHandItem().getItem() instanceof KatanaItem
                    && !player.isSpectator() && animation == null) {
                KatanaNetwork.requestToggle();
            }
        }
    }

    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || !event.isAttack()
                || !(player.getMainHandItem().getItem() instanceof KatanaItem)) return;
        if (!KatanaItem.isDrawn(player.getMainHandItem()) || currentAnimation(player) != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void firstPerson(RenderHandEvent event) {
        var client = Minecraft.getInstance();
        var player = client.player;
        ItemStack stack = event.getItemStack();
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND
                || !(stack.getItem() instanceof KatanaItem)) return;
        float withdrawal = withdrawal(player, event.getPartialTick());
        // Vanilla can still hold the previous sheathed stack when the draw animation finishes.
        if (withdrawal == 1 && KatanaItem.isDrawn(stack)) return;
        event.setCanceled(true);

        PoseStack view = event.getPoseStack();
        HumanoidArm mainArm = player.getMainArm();
        float side = mainArm == HumanoidArm.RIGHT ? 1 : -1;

        PoseStack belt = new PoseStack();
        belt.translate(-side * 0.39F, -0.48F, -0.92F);
        belt.mulPose(Axis.ZP.rotationDegrees(side * 132));
        belt.mulPose(Axis.XP.rotationDegrees(-18));

        PoseStack hand = new PoseStack();
        float swing = event.getSwingProgress();
        float swingRoot = Mth.sqrt(swing);
        hand.translate(-side * 0.4F * Mth.sin(swingRoot * Mth.PI),
                0.2F * Mth.sin(swingRoot * Mth.TWO_PI), -0.2F * Mth.sin(swing * Mth.PI));
        var vanillaHand = (ItemInHandRendererInvoker) client.gameRenderer.itemInHandRenderer;
        vanillaHand.hex_ranthought$applyItemArmTransform(hand, mainArm, event.getEquipProgress());
        vanillaHand.hex_ranthought$applyItemArmAttackTransform(hand, mainArm, swing);
        applyItemTransform(hand, stack, mainArm == HumanoidArm.RIGHT
                ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, mainArm);

        PoseStack blade = bladePose(belt, hand, withdrawal);
        // Lower the empty scabbard out of view after the blade clears the mouth.
        if (withdrawal < 1) {
            PoseStack scabbard = new PoseStack();
            float lowering = smooth(Mth.clamp((withdrawal - 0.60F) / 0.40F, 0, 1));
            scabbard.translate(0, -0.65F * lowering, 0);
            applyPose(scabbard, belt);
            renderPart(SCABBARD, stack, view, scabbard, event.getMultiBufferSource(), event.getPackedLight());
        }

        renderPart(BLADE, stack, view, blade, event.getMultiBufferSource(), event.getPackedLight());
    }

    public static void posePlayer(PlayerModel<?> model, AbstractClientPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof KatanaItem)) return;
        float partialTick = Minecraft.getInstance().getFrameTime();
        float withdrawal = withdrawal(player, partialTick);
        if (withdrawal == 0 || withdrawal == 1) return;

        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        float side = right ? 1 : -1;
        var arm = right ? model.rightArm : model.leftArm;
        float weight = smooth(4 * withdrawal * (1 - withdrawal));
        arm.xRot = Mth.lerp(weight, arm.xRot, -0.85F);
        arm.yRot = Mth.lerp(weight, arm.yRot, -side * 0.16F);
        arm.zRot = Mth.lerp(weight, arm.zRot, side * 0.20F);
        (right ? model.rightSleeve : model.leftSleeve).copyFrom(arm);
    }

    public static float withdrawal(AbstractClientPlayer player, float partialTick) {
        Animation animation = currentAnimation(player);
        if (animation == null) return KatanaItem.isDrawn(player.getMainHandItem()) ? 1 : 0;
        return animation.withdrawal(player.level().getGameTime(), partialTick);
    }

    private static Animation currentAnimation(AbstractClientPlayer player) {
        Animation animation = ANIMATIONS.get(player);
        if (animation == null) return null;
        ItemStack held = player.getMainHandItem();
        // The equipment update can arrive after the animation reaches its last pose.
        if (!(held.getItem() instanceof KatanaItem) || selectedSlot(player) != animation.slot
                || animation.hasSettled(player.level().getGameTime(), KatanaItem.isDrawn(held))) {
            ANIMATIONS.remove(player);
            return null;
        }
        return animation;
    }

    private static int selectedSlot(AbstractClientPlayer player) {
        return player instanceof LocalPlayer ? player.getInventory().selected : -1;
    }

    static PoseStack bladePose(PoseStack belt, PoseStack hand, float withdrawal) {
        final float clearance = 0.60F;
        if (withdrawal == 0) return belt;
        if (withdrawal == 1) return hand;
        PoseStack blade = new PoseStack();
        applyPose(blade, belt);
        blade.translate(0, -1.15F * smooth(Math.min(withdrawal / clearance, 1)), 0);
        if (withdrawal <= clearance) return blade;

        float amount = smooth((withdrawal - clearance) / (1 - clearance));
        var from = blade.last().pose();
        var to = hand.last().pose();
        Vector3f position = from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()), amount);
        Quaternionf rotation = from.getUnnormalizedRotation(new Quaternionf())
                .slerp(to.getUnnormalizedRotation(new Quaternionf()), amount);
        Vector3f scale = from.getScale(new Vector3f()).lerp(to.getScale(new Vector3f()), amount);
        PoseStack result = new PoseStack();
        result.translate(position.x, position.y, position.z);
        result.mulPose(rotation);
        result.scale(scale.x, scale.y, scale.z);
        return result;
    }

    static void applyItemTransform(PoseStack pose, ItemStack stack, ItemDisplayContext context, HumanoidArm arm) {
        var client = Minecraft.getInstance();
        var model = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
        model.getTransforms().getTransform(context).apply(arm == HumanoidArm.LEFT, pose);
    }

    static void renderPart(ResourceLocation part, ItemStack stack, PoseStack view, PoseStack transform,
                           MultiBufferSource buffers, int light) {
        var minecraft = Minecraft.getInstance();
        var model = minecraft.getModelManager().getModel(part);
        view.pushPose();
        applyPose(view, transform);
        minecraft.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, view, buffers,
                light, OverlayTexture.NO_OVERLAY, model);
        view.popPose();
    }

    private static void applyPose(PoseStack target, PoseStack source) {
        target.mulPoseMatrix(source.last().pose());
        target.last().normal().mul(source.last().normal());
    }

    private static float smooth(float progress) {
        return progress * progress * (3 - 2 * progress);
    }
}
