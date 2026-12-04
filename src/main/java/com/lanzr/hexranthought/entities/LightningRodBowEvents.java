package com.lanzr.hexranthought.entities;

import com.lanzr.hexranthought.HexRanthought;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.ArrowNockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Lets a vanilla bow use lightning rods when selected as ammunition. */
@Mod.EventBusSubscriber(modid = HexRanthought.ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LightningRodBowEvents {
    private LightningRodBowEvents() {}

    @SubscribeEvent public static void onNock(ArrowNockEvent event) {
        if (!event.getBow().is(Items.BOW)) return;
        Player player = event.getEntity();
        if (rodAmmo(player, event.getBow(), event.getHand()).isEmpty()) return;

        player.startUsingItem(event.getHand());
        event.setAction(InteractionResultHolder.consume(event.getBow()));
    }

    @SubscribeEvent public static void onLoose(ArrowLooseEvent event) {
        if (!event.getBow().is(Items.BOW)) return;
        Player player = event.getEntity();
        ItemStack rod = rodAmmo(player, event.getBow(), player.getUsedItemHand());
        if (rod.isEmpty()) return;

        // The vanilla bow only accepts ArrowItem, so stop its release path on both sides.
        event.setCanceled(true);
        float power = BowItem.getPowerForTime(event.getCharge());
        if (power < 0.1f || event.getLevel().isClientSide) return;

        LightningRodArrow projectile = new LightningRodArrow(event.getLevel(), player);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, power * 3.0f, 1.0f);
        if (power == 1.0f) projectile.setCritArrow(true);

        int powerLevel = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, event.getBow());
        if (powerLevel > 0)
            projectile.setBaseDamage(projectile.getBaseDamage() + powerLevel * 0.5 + 0.5);
        int punchLevel = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, event.getBow());
        if (punchLevel > 0) projectile.setKnockback(punchLevel);
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, event.getBow()) > 0)
            projectile.setSecondsOnFire(100);
        if (player.getAbilities().instabuild) projectile.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;

        if (!event.getLevel().addFreshEntity(projectile)) return;
        event.getBow().hurtAndBreak(1, player, user -> user.broadcastBreakEvent(player.getUsedItemHand()));
        if (!player.getAbilities().instabuild) {
            rod.shrink(1);
            player.getInventory().setChanged();
        }
        event.getLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0f,
                1.0f / (player.getRandom().nextFloat() * 0.4f + 1.2f) + power * 0.5f);
        player.awardStat(Stats.ITEM_USED.get(event.getBow().getItem()));
    }

    private static ItemStack rodAmmo(Player player, ItemStack bow, InteractionHand bowHand) {
        InteractionHand otherHand = bowHand == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack other = player.getItemInHand(otherHand);
        if (other.is(Items.LIGHTNING_ROD)) return other;

        // Keep vanilla arrows (including an Infinity bow's virtual arrow) ahead of inventory rods.
        if (!player.getProjectile(bow).isEmpty() || player.getAbilities().instabuild
                || EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, bow) > 0)
            return ItemStack.EMPTY;

        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(Items.LIGHTNING_ROD)) return stack;
        }
        return ItemStack.EMPTY;
    }
}
