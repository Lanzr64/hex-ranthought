package com.lanzr.hexranthought.items;

import com.lanzr.hexranthought.HexRanthought;
import com.lanzr.hexranthought.network.KatanaNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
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
        IDLE(0), DRAW(8), SHEATHE(10);

        public final int duration;

        Action(int duration) {
            this.duration = duration;
        }
    }

    private record Transition(Action action, ServerLevel level, ItemStack stack, int slot, long start) {}

    private static final Map<ServerPlayer, Transition> ACTIVE = new WeakHashMap<>();

    private KatanaCombat() {}

    public static void requestToggle(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof KatanaItem) || !canAct(player) || ACTIVE.containsKey(player)) return;
        boolean drawn = KatanaItem.isDrawn(stack);

        Action action = drawn ? Action.SHEATHE : Action.DRAW;
        ServerLevel level = player.serverLevel();
        long start = level.getGameTime();
        ACTIVE.put(player, new Transition(action, level, stack, player.getInventory().selected, start));
        KatanaNetwork.broadcast(player, action, start);
        level.playSound(null, player, SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS,
                0.5F, drawn ? 0.75F : 1.35F);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Transition transition = ACTIVE.get(player);
        if (transition == null) return;

        if (!canAct(player) || player.level() != transition.level || player.getMainHandItem() != transition.stack
                || player.getInventory().selected != transition.slot) {
            ACTIVE.remove(player);
            KatanaNetwork.broadcast(player, Action.IDLE, player.level().getGameTime());
        } else if (transition.level.getGameTime() - transition.start >= transition.action.duration) {
            KatanaItem.setDrawn(transition.stack, transition.action == Action.DRAW);
            ACTIVE.remove(player);
        }
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer wielder) {
            Transition transition = ACTIVE.get(wielder);
            if (transition != null) KatanaNetwork.send(watcher, wielder, transition.action, transition.start);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ACTIVE.remove(player);
    }

    @SubscribeEvent
    public static void vanillaAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof KatanaItem && (!KatanaItem.isDrawn(stack) || ACTIVE.containsKey(player))) {
            event.setCanceled(true);
        }
    }

    private static boolean canAct(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem();
    }
}
