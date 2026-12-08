package com.lanzr.hexranthought.items;

import com.lanzr.hexranthought.HexRanthought;
import com.lanzr.hexranthought.network.KatanaNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = HexRanthought.ID)
public final class KatanaCombat {
    public enum Action {
        IDLE(0), DRAW(8), SHEATHE(10), SLASH(10);

        public final int duration;

        Action(int duration) {
            this.duration = duration;
        }
    }

    private record Swing(Action action, ServerLevel level, ItemStack stack, int slot, long start) {}

    private static final int IMPACT_TICK = 3;
    private static final Map<ServerPlayer, Swing> ACTIVE = new WeakHashMap<>();
    private static ServerPlayer resolvingAttack;

    private KatanaCombat() {}

    public static void request(ServerPlayer player, boolean toggle) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof KatanaItem) || !canAct(player) || ACTIVE.containsKey(player)) return;
        boolean drawn = KatanaItem.isDrawn(stack);
        if (!toggle && (!drawn || player.getAttackStrengthScale(0.5F) < 0.9F)) return;

        Action action = toggle ? (drawn ? Action.SHEATHE : Action.DRAW) : Action.SLASH;
        ServerLevel level = player.serverLevel();
        long start = level.getGameTime();
        ACTIVE.put(player, new Swing(action, level, stack, player.getInventory().selected, start));
        KatanaNetwork.broadcast(player, action, start);
        if (toggle) {
            level.playSound(null, player, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS,
                    0.5F, drawn ? 0.75F : 1.35F);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Swing swing = ACTIVE.get(player);
        if (swing == null) return;

        long elapsed = player.serverLevel().getGameTime() - swing.start;
        if (!canAct(player) || player.level() != swing.level || player.getMainHandItem() != swing.stack
                || player.getInventory().selected != swing.slot) {
            ACTIVE.remove(player);
            KatanaNetwork.broadcast(player, Action.IDLE, player.level().getGameTime());
        } else if (elapsed == IMPACT_TICK && swing.action == Action.SLASH) {
            strike(player);
        } else if (elapsed >= swing.action.duration) {
            if (swing.action == Action.DRAW || swing.action == Action.SHEATHE) {
                KatanaItem.setDrawn(swing.stack, swing.action == Action.DRAW);
            }
            ACTIVE.remove(player);
        }
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer wielder) {
            Swing swing = ACTIVE.get(wielder);
            if (swing != null) KatanaNetwork.send(watcher, wielder, swing.action, swing.start);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ACTIVE.remove(player);
    }

    @SubscribeEvent
    public static void vanillaAttack(AttackEntityEvent event) {
        if (event.getEntity().getMainHandItem().getItem() instanceof KatanaItem && event.getEntity() != resolvingAttack) {
            event.setCanceled(true);
        }
    }

    private static boolean canAct(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem();
    }

    private static void strike(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = start.add(look.scale(player.getEntityReach()));
        Vec3 limit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(level, player, start, limit,
                new AABB(start, limit).inflate(1.0), entity -> entity.isPickable() && !entity.isSpectator());

        Vec3 flash = start.add(look.scale(Math.min(1.1, start.distanceTo(limit)))).add(0, -0.25, 0);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, flash.x, flash.y, flash.z, 1, 0, 0, 0, 0);
        level.playSound(null, player, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.45F, 1.12F);
        Entity target = hit == null ? null : hit.getEntity();
        if (target != null && target.isAttackable()
                && (!(target instanceof ServerPlayer other) || player.canHarmPlayer(other))) {
            resolvingAttack = player;
            try {
                player.attack(target);
            } finally {
                resolvingAttack = null;
            }
        } else {
            player.resetAttackStrengthTicker();
        }
    }
}
