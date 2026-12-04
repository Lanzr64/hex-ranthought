package com.lanzr.hexranthought.entities;

import net.minecraft.world.entity.LivingEntity;

/** Shared damage bonus for spells hitting a creature with a lodged rod. */
public final class LightningRodDamage {
    public static final float BONUS = 20.0f;
    public static final String SPELL_LIGHTNING_TAG = "HexRanthoughtSpellLightning";

    private LightningRodDamage() {}

    public static float bonusFor(LivingEntity target) {
        return ((LightningRodStuck) target).hex_ranthought$getStuckRodCount() > 0 ? BONUS : 0.0f;
    }
}
