package com.lanzr.hexranthought.items;

import at.petrak.hexcasting.api.casting.eval.env.PackagedItemCastEnv;
import at.petrak.hexcasting.common.items.magic.ItemArtifact;
import com.lanzr.hexranthought.casting.EchoArtifactCastEnv;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

public final class EchoArtifactItem extends ItemArtifact {
    // Accessed only by the server thread. Interrupted uses can be replaced without editing the stack's NBT.
    private final Map<ServerPlayer, StartedUse> startedUses = new WeakHashMap<>();

    public EchoArtifactItem(Properties properties) {
        super(properties);
    }

    @Override public int numVariants() {
        return 6;
    }

    @Override public int getUseDuration(ItemStack stack) {
        return 72_000;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!hasHex(stack) || player.isUsingItem()) return InteractionResultHolder.fail(stack);

        StartedUse started = new StartedUse(hand, stack, level.dimension(),
                player.getEyePosition(), player.getLookAngle());
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.getUseItem() == stack) {
            startedUses.put(serverPlayer, started);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remainingTicks) {
        if (!(user instanceof ServerPlayer player)) return;
        StartedUse started = startedUses.get(player);
        if (started == null) return;

        try {
            if (started.stack() == stack && started.dimension().equals(level.dimension())
                    && player.getUsedItemHand() == started.hand() && player.getItemInHand(started.hand()) == stack) {
                super.use(level, player, started.hand());
            }
        } finally {
            startedUses.remove(player);
        }
    }

    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer player) startedUses.remove(player);
        return stack;
    }

    public PackagedItemCastEnv createCastEnvironment(ServerPlayer player, InteractionHand hand) {
        StartedUse started = startedUses.get(player);
        if (started != null && started.hand() == hand && started.stack() == player.getItemInHand(hand)) {
            return new EchoArtifactCastEnv(player, hand, started.eyePosition(), started.lookDirection());
        }
        return new PackagedItemCastEnv(player, hand);
    }

    private record StartedUse(InteractionHand hand, ItemStack stack, ResourceKey<Level> dimension,
                              Vec3 eyePosition, Vec3 lookDirection) {}
}
