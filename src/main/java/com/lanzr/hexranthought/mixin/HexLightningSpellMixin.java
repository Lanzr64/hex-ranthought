package com.lanzr.hexranthought.mixin;

import com.lanzr.hexranthought.entities.LightningRodDamage;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Marks only the lightning bolts created by Hex Casting's lightning spell. */
@Mixin(targets = "at.petrak.hexcasting.common.casting.actions.spells.great.OpLightning$Spell", remap = false)
public abstract class HexLightningSpellMixin {
    @ModifyArg(method = "cast", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addWithUUID(Lnet/minecraft/world/entity/Entity;)Z",
            remap = true), index = 0)
    private Entity hex_ranthought$markSpellLightning(Entity bolt) {
        bolt.getPersistentData().putBoolean(LightningRodDamage.SPELL_LIGHTNING_TAG, true);
        return bolt;
    }
}
