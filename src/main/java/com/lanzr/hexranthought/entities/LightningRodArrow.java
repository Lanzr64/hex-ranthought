package com.lanzr.hexranthought.entities;

import com.lanzr.hexranthought.HexRanthought;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Arrow physics with a lightning rod as both the visible projectile and pickup item. */
public final class LightningRodArrow extends AbstractArrow implements ItemSupplier {
    private static final double BASE_DAMAGE = 1.5;

    public LightningRodArrow(EntityType<? extends LightningRodArrow> type, Level level) {
        super(type, level);
        setBaseDamage(BASE_DAMAGE);
    }

    public LightningRodArrow(Level level, LivingEntity shooter) {
        super(HexRanthought.LIGHTNING_ROD_ARROW.get(), shooter, level);
        setBaseDamage(BASE_DAMAGE);
    }

    @Override protected ItemStack getPickupItem() {
        return new ItemStack(Items.LIGHTNING_ROD);
    }

    @Override protected void onHitEntity(EntityHitResult hit) {
        LivingEntity living = hit.getEntity() instanceof LivingEntity target ? target : null;
        int arrowsBefore = living == null ? 0 : living.getArrowCount();
        super.onHitEntity(hit);
        if (!level().isClientSide && isRemoved() && living != null) {
            // AbstractArrow adds a vanilla arrow to the model; replace it with our rod layer.
            if (living.getArrowCount() > arrowsBefore) {
                living.setArrowCount(arrowsBefore);
                if (living.isAlive()) ((LightningRodStuck) living).hex_ranthought$addStuckRod();
            }
        }
    }

    @Override public ItemStack getItem() {
        return new ItemStack(Items.LIGHTNING_ROD);
    }
}
