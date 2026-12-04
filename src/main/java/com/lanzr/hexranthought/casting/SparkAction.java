package com.lanzr.hexranthought.casting;

import at.petrak.hexcasting.api.casting.OperatorUtils;
import at.petrak.hexcasting.api.casting.RenderedSpell;
import at.petrak.hexcasting.api.casting.castables.SpellAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.eval.OperationResult;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.misc.MediaConstants;
import com.lanzr.hexranthought.HexRanthought;
import com.lanzr.hexranthought.entities.LightningRodDamage;
import com.lanzr.hexranthought.network.ArcNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Sends a short arc from the caster to one living target. */
public final class SparkAction implements SpellAction {
    private static final long COST = MediaConstants.DUST_UNIT;
    private static final float BASE_DAMAGE = 3.0f;
    private static final float CHARGE_DAMAGE_PER_LEVEL = 10.0f;
    private static final int CHARGE_DURATION_TICKS = 30 * 20;

    @Override public int getArgc() { return 1; }

    @Override public boolean hasCastingSound(CastingEnvironment env) {
        return SpellAction.DefaultImpls.hasCastingSound(this, env);
    }

    @Override public boolean awardsCastingStat(CastingEnvironment env) {
        return SpellAction.DefaultImpls.awardsCastingStat(this, env);
    }

    @Override public Result executeWithUserdata(List<? extends Iota> args, CastingEnvironment env, CompoundTag userData) {
        return SpellAction.DefaultImpls.executeWithUserdata(this, args, env, userData);
    }

    @Override public OperationResult operate(CastingEnvironment env, CastingImage image, SpellContinuation continuation) {
        return SpellAction.DefaultImpls.operate(this, env, image, continuation);
    }

    @Override public Result execute(List<? extends Iota> args, CastingEnvironment env) {
        LivingEntity target = OperatorUtils.getLivingEntityButNotArmorStand(args, 0, getArgc());
        env.assertEntityInRange(target);
        return new Result(new SparkSpell(target), COST, List.of(), 0);
    }

    private record SparkSpell(LivingEntity target) implements RenderedSpell {
        @Override public void cast(CastingEnvironment env) {
            ServerLevel level = env.getWorld();
            LivingEntity caster = env.getCastingEntity();
            if (caster == null || !caster.isAlive() || caster.level() != level
                    || !target.isAlive() || target.level() != level) return;

            Vec3 start = caster.getEyePosition();
            Vec3 end = target.getBoundingBox().getCenter();
            int color = env.getPigment().getColorProvider()
                    .getColor((float) level.getGameTime(), start) & 0xFFFFFF;
            ArcNetwork.send(level, List.of(start, end), color);
            level.playSound(null, start.x, start.y, start.z,
                    HexRanthought.THAUMIC_SHOCK_SOUND.get(), SoundSource.PLAYERS, 0.7f * (2.0f / 3.0f),
                    1.2f + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.2f);

            MobEffect charged = HexRanthought.CHARGED.get();
            MobEffectInstance charge = caster.getEffect(charged);
            int chargeLevel = charge == null ? 0 : charge.getAmplifier() + 1;
            float rodBonus = LightningRodDamage.bonusFor(target);
            float damage = BASE_DAMAGE + CHARGE_DAMAGE_PER_LEVEL * chargeLevel + rodBonus;

            boolean selfTarget = target == caster;
            // Self-inflicted magic should still work on servers with PvP disabled.
            boolean damaged = target.hurt(selfTarget ? level.damageSources().magic()
                    : level.damageSources().indirectMagic(caster, caster), damage);
            if (selfTarget && damaged && caster.isAlive()) {
                int amplifier = rodBonus > 0.0f ? 1 : 0;
                caster.forceAddEffect(new MobEffectInstance(charged, CHARGE_DURATION_TICKS, amplifier), caster);
            }
        }

        @Override public CastingImage cast(CastingEnvironment env, CastingImage image) {
            return RenderedSpell.DefaultImpls.cast(this, env, image);
        }
    }
}
