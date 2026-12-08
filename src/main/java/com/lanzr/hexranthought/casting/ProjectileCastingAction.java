package com.lanzr.hexranthought.casting;

import at.petrak.hexcasting.api.casting.OperatorUtils;
import at.petrak.hexcasting.api.casting.ParticleSpray;
import at.petrak.hexcasting.api.casting.RenderedSpell;
import at.petrak.hexcasting.api.casting.castables.SpellAction;
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment;
import at.petrak.hexcasting.api.casting.eval.OperationResult;
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage;
import at.petrak.hexcasting.api.casting.eval.vm.SpellContinuation;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.mishaps.MishapBadOffhandItem;
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota;
import at.petrak.hexcasting.api.misc.MediaConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Launches one inventory item from a position with the supplied initial velocity. */
public final class ProjectileCastingAction implements SpellAction {
    @Override public int getArgc() { return 2; }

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
        Vec3 start = OperatorUtils.getVec3(args, 0, getArgc());
        Vec3 velocity = OperatorUtils.getVec3(args, 1, getArgc());
        double speedSquared = velocity.lengthSqr();
        if (!finite(start))
            throw MishapInvalidIota.ofType(args.get(0), 0, "finite vector");
        if (!finite(velocity) || speedSquared == 0 || !Double.isFinite(speedSquared))
            throw MishapInvalidIota.ofType(args.get(1), 1, "non-zero finite vector");
        double mediaCost = speedSquared * MediaConstants.DUST_UNIT;
        if (!Double.isFinite(mediaCost) || mediaCost >= 0x1.0p63)
            throw MishapInvalidIota.ofType(args.get(1), 1, "velocity with a finite media cost");
        env.assertVecInWorld(start);
        env.assertVecInRange(start);
        if (env.queryForMatchingStack(stack -> !stack.isEmpty()) == null)
            throw MishapBadOffhandItem.of(ItemStack.EMPTY, "projectile");

        return new Result(new LaunchSpell(start, velocity), Math.max(1L, (long) Math.ceil(mediaCost)),
                List.of(ParticleSpray.cloud(start, 1, 10)), 0);
    }

    private static boolean finite(Vec3 vector) {
        return Double.isFinite(vector.x) && Double.isFinite(vector.y) && Double.isFinite(vector.z);
    }

    private record LaunchSpell(Vec3 start, Vec3 velocity) implements RenderedSpell {
        @Override public void cast(CastingEnvironment env) {
            // Use the same item discovery and extraction methods as Place Block.
            ItemStack selected = env.queryForMatchingStack(stack -> !stack.isEmpty());
            if (selected == null || selected.isEmpty()) return;
            ItemStack one = selected.copy();
            one.setCount(1);
            if (!env.withdrawItem(stack -> ItemStack.isSameItemSameTags(stack, one), 1, false)) return;

            ServerLevel level = env.getWorld();
            Entity launched = makeEntity(level, one, start, velocity, env);
            if (launched == null || !level.addFreshEntity(launched)) return;
            env.withdrawItem(stack -> ItemStack.isSameItemSameTags(stack, one), 1, true);
        }

        @Override public CastingImage cast(CastingEnvironment env, CastingImage image) {
            return RenderedSpell.DefaultImpls.cast(this, env, image);
        }
    }

    private static Entity makeEntity(ServerLevel level, ItemStack stack, Vec3 start, Vec3 velocity,
                                     CastingEnvironment env) {
        Projectile projectile = null;
        if (stack.getItem() instanceof ArrowItem arrowItem) {
            AbstractArrow arrow;
            if (env.getCastingEntity() != null) {
                arrow = arrowItem.createArrow(level, stack, env.getCastingEntity());
                arrow.setPos(start.x, start.y, start.z);
            } else if (stack.is(Items.SPECTRAL_ARROW)) {
                arrow = new SpectralArrow(level, start.x, start.y, start.z);
            } else {
                Arrow regular = new Arrow(level, start.x, start.y, start.z);
                regular.setEffectsFromItem(stack);
                arrow = regular;
            }
            projectile = arrow;
        } else if (stack.is(Items.FIRE_CHARGE)) {
            projectile = new SmallFireball(level, start.x, start.y, start.z,
                    velocity.x, velocity.y, velocity.z);
        } else if (stack.is(Items.SNOWBALL)) {
            projectile = new Snowball(level, start.x, start.y, start.z);
        } else if (stack.is(Items.EGG)) {
            projectile = new ThrownEgg(level, start.x, start.y, start.z);
        } else if (stack.is(Items.EXPERIENCE_BOTTLE)) {
            projectile = new ThrownExperienceBottle(level, start.x, start.y, start.z);
        } else if (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
            ThrownPotion potion = new ThrownPotion(level, start.x, start.y, start.z);
            potion.setItem(stack);
            projectile = potion;
        } else if (stack.is(Items.FIREWORK_ROCKET)) {
            projectile = new FireworkRocketEntity(level, stack, start.x, start.y, start.z, true);
        }

        if (projectile != null) {
            if (env.getCastingEntity() != null) projectile.setOwner(env.getCastingEntity());
            projectile.shoot(velocity.x, velocity.y, velocity.z, 1.0f, 0.0f);
            projectile.setDeltaMovement(velocity);
            return projectile;
        }

        ItemEntity dropped = new ItemEntity(level, start.x, start.y, start.z, stack);
        dropped.setDefaultPickUpDelay();
        dropped.setDeltaMovement(velocity);
        return dropped;
    }
}
