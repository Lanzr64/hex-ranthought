package com.lanzr.hexranthought.client;

import com.lanzr.hexranthought.HexRanthought;
import com.lanzr.hexranthought.items.KatanaCombat.Action;
import com.lanzr.hexranthought.items.KatanaItem;
import com.lanzr.hexranthought.network.KatanaNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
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

    private record Animation(Action action, long start) {}

    private static final Map<AbstractClientPlayer, Animation> ANIMATIONS = new WeakHashMap<>();
    private static boolean drawingFirstPersonArm;

    private KatanaClient() {}

    public static void play(int entityId, Action action, long start) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(entityId) instanceof AbstractClientPlayer player) {
            if (action == Action.IDLE) ANIMATIONS.remove(player);
            else ANIMATIONS.put(player, new Animation(action, start));
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var player = Minecraft.getInstance().player;
        while (TOGGLE.consumeClick()) {
            if (player != null && player.getMainHandItem().getItem() instanceof KatanaItem
                    && !player.isSpectator() && action(player) == Action.IDLE) {
                KatanaNetwork.request(true);
            }
        }
    }

    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || !event.isAttack()
                || !(player.getMainHandItem().getItem() instanceof KatanaItem)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (action(player) == Action.IDLE && KatanaItem.isDrawn(player.getMainHandItem())) {
            KatanaNetwork.request(false);
        }
    }

    @SubscribeEvent
    public static void firstPerson(RenderHandEvent event) {
        var client = Minecraft.getInstance();
        var player = client.player;
        ItemStack stack = event.getItemStack();
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND
                || !(stack.getItem() instanceof KatanaItem)) return;
        event.setCanceled(true);

        PoseStack view = event.getPoseStack();
        float side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        float partialTick = event.getPartialTick();
        Action action = action(player);
        float slash = action == Action.SLASH ? slashAngle(elapsed(player, partialTick)) : 0;
        float withdrawal = withdrawal(player, stack, partialTick);

        PoseStack belt = new PoseStack();
        belt.translate(-side * 0.39F, -0.48F, -0.92F);
        belt.mulPose(Axis.ZP.rotationDegrees(side * 132));
        belt.mulPose(Axis.XP.rotationDegrees(-18));

        PoseStack hand = new PoseStack();
        hand.translate(side * (0.50F + slash * 0.009F), -0.40F, -0.95F);
        hand.mulPose(Axis.YP.rotationDegrees(side * slash));
        hand.mulPose(Axis.ZP.rotationDegrees(side * (22 - slash * 0.60F)));
        hand.mulPose(Axis.XP.rotationDegrees(-23));

        if (withdrawal < 1) {
            renderPart(SCABBARD, stack, view, belt, event.getMultiBufferSource(), event.getPackedLight());
        }
        PoseStack blade = bladePose(belt, hand, withdrawal);
        if (withdrawal > 0) {
            view.pushPose();
            applyPose(view, blade);
            view.translate(-side * 0.07F, -0.04F, 0.10F);
            view.mulPose(Axis.XP.rotationDegrees(-73));
            view.mulPose(Axis.ZP.rotationDegrees(side * 16));
            view.translate(side * 0.32F, -0.59F, 0);
            PlayerRenderer renderer = (PlayerRenderer) client.getEntityRenderDispatcher().getRenderer(player);
            drawingFirstPersonArm = true;
            try {
                if (side > 0) renderer.renderRightHand(view, event.getMultiBufferSource(), event.getPackedLight(), player);
                else renderer.renderLeftHand(view, event.getMultiBufferSource(), event.getPackedLight(), player);
            } finally {
                drawingFirstPersonArm = false;
                view.popPose();
            }
        }
        renderPart(BLADE, stack, view, blade, event.getMultiBufferSource(), event.getPackedLight());
    }

    public static void posePlayer(PlayerModel<?> model, AbstractClientPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (drawingFirstPersonArm || !(stack.getItem() instanceof KatanaItem)) return;
        float partialTick = Minecraft.getInstance().getFrameTime();
        Action action = action(player);
        float withdrawal = withdrawal(player, stack, partialTick);
        if (withdrawal == 0) return;

        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        float side = right ? 1 : -1;
        var arm = right ? model.rightArm : model.leftArm;
        float slash = action == Action.SLASH ? slashAngle(elapsed(player, partialTick)) : 0;
        float weight = smooth(Mth.clamp(withdrawal * 3, 0, 1));
        arm.xRot = Mth.lerp(weight, arm.xRot, -0.85F - Math.abs(slash) * 0.009F);
        arm.yRot = Mth.lerp(weight, arm.yRot, -side * (0.16F + slash * Mth.DEG_TO_RAD));
        arm.zRot = Mth.lerp(weight, arm.zRot, side * (0.20F + slash * 0.004F));
        (right ? model.rightSleeve : model.leftSleeve).copyFrom(arm);
    }

    static float withdrawal(AbstractClientPlayer player, ItemStack stack, float partialTick) {
        Action action = action(player);
        return switch (action) {
            case DRAW -> smooth(Mth.clamp(elapsed(player, partialTick) / action.duration, 0, 1));
            case SHEATHE -> 1 - smooth(Mth.clamp(elapsed(player, partialTick) / action.duration, 0, 1));
            case SLASH -> 1;
            case IDLE -> KatanaItem.isDrawn(stack) ? 1 : 0;
        };
    }

    private static Action action(AbstractClientPlayer player) {
        Animation animation = ANIMATIONS.get(player);
        if (animation == null) return Action.IDLE;
        if (player.level().getGameTime() - animation.start <= animation.action.duration) return animation.action;
        ANIMATIONS.remove(player);
        return Action.IDLE;
    }

    private static float elapsed(AbstractClientPlayer player, float partialTick) {
        Animation animation = ANIMATIONS.get(player);
        return animation == null ? 0 : Math.max(0, player.level().getGameTime() - animation.start + partialTick);
    }

    private static float slashAngle(float ticks) {
        if (ticks < 2) return Mth.lerp(smooth(ticks / 2), 0, 52);
        if (ticks < 5) return Mth.lerp(smooth((ticks - 2) / 3), 52, -64);
        return Mth.lerp(smooth(Mth.clamp((ticks - 5) / 5, 0, 1)), -64, 0);
    }

    static PoseStack bladePose(PoseStack belt, PoseStack hand, float withdrawal) {
        final float clearance = 0.60F;
        PoseStack blade = new PoseStack();
        applyPose(blade, belt);
        blade.translate(0, -0.94F * Math.min(withdrawal / clearance, 1), 0);
        if (withdrawal <= clearance) return blade;

        float amount = smooth((withdrawal - clearance) / (1 - clearance));
        var from = blade.last().pose();
        var to = hand.last().pose();
        Vector3f position = from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()), amount);
        Quaternionf rotation = from.getNormalizedRotation(new Quaternionf())
                .slerp(to.getNormalizedRotation(new Quaternionf()), amount);
        PoseStack result = new PoseStack();
        result.translate(position.x, position.y, position.z);
        result.mulPose(rotation);
        return result;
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
        var matrix = source.last().pose();
        Vector3f position = matrix.getTranslation(new Vector3f());
        target.translate(position.x, position.y, position.z);
        target.mulPose(matrix.getNormalizedRotation(new Quaternionf()));
    }

    private static float smooth(float progress) {
        return progress * progress * (3 - 2 * progress);
    }
}
