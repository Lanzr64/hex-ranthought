package com.lanzr.hexranthought.mixin;

import com.lanzr.hexranthought.entities.LightningRodDamage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightningBolt.class)
public abstract class LightningBoltDamageMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;thunderHit(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LightningBolt;)V"))
    private void hex_ranthought$damageStuckTarget(Entity target, ServerLevel level, LightningBolt bolt) {
        if (!(target instanceof LivingEntity living)
                || !bolt.getPersistentData().getBoolean(LightningRodDamage.SPELL_LIGHTNING_TAG)) {
            target.thunderHit(level, bolt);
            return;
        }

        float bonus = LightningRodDamage.bonusFor(living);
        if (bonus == 0.0f) {
            target.thunderHit(level, bolt);
            return;
        }

        float originalDamage = bolt.getDamage();
        // Some mobs replace thunderHit entirely (for example, pigs and villagers).
        // Apply the combined damage here, then let their normal lightning reaction run.
        living.hurt(level.damageSources().lightningBolt(), originalDamage + bonus);
        bolt.setDamage(0.0f);
        try {
            target.thunderHit(level, bolt);
        } finally {
            bolt.setDamage(originalDamage);
        }
    }
}
