package com.lanzr.hexranthought.client;

import com.lanzr.hexranthought.HexRanthought;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.List;

/** Local visual test for the blade renderer; unavailable in packaged releases. */
@Mod.EventBusSubscriber(modid = HexRanthought.ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SpatialBladePreview {
    private static boolean enabled;
    private static int ticks;
    private static boolean captured;
    private static final boolean AUTO_CAPTURE = Boolean.getBoolean("hex_ranthought.bladePreviewCapture");

    private SpatialBladePreview() {}

    @SubscribeEvent public static void registerCommands(RegisterClientCommandsEvent event) {
        if (FMLEnvironment.production) return;
        event.getDispatcher().register(Commands.literal("bladepreview").executes(context -> {
            enabled = !enabled;
            ticks = 0;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null)
                mc.player.sendSystemMessage(Component.literal("Spatial blade preview " + (enabled ? "on" : "off")));
            if (enabled) draw();
            return 1;
        }));
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (FMLEnvironment.production || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (AUTO_CAPTURE && !captured && mc.level != null && mc.player != null) enabled = true;
        if (!enabled) return;
        if (mc.level == null || mc.player == null) {
            enabled = false;
            ticks = 0;
            return;
        }
        if (!mc.isPaused() && ++ticks % (AUTO_CAPTURE ? 2 : 8) == 0) draw();
    }

    @SubscribeEvent public static void capture(RenderGuiEvent.Post event) {
        if (!AUTO_CAPTURE || captured || ticks < 80) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.screen != null) return;
        captured = true;
        enabled = false;
        Screenshot.grab(mc.gameDirectory, "spatial-blade-preview.png", mc.getMainRenderTarget(),
                message -> System.out.println("Spatial blade preview screenshot: " + message.getString()));
    }

    private static void draw() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 forward = mc.player.getLookAngle();
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 right = forward.cross(up);
        if (right.lengthSqr() < 1.0e-8) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 center = eye.add(forward.scale(6));
        Vec3 start = center.subtract(right.scale(3)).add(up.scale(1.3));
        Vec3 end = center.add(right.scale(3)).subtract(up.scale(1.3));
        ArcClientEffects.showStraight(List.of(start, end), 0x5DCCFF);
    }
}
