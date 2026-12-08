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
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBlock;
import at.petrak.hexcasting.api.casting.mishaps.MishapBadLocation;
import at.petrak.hexcasting.api.misc.MediaConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.TierSortingRegistry;

import java.util.List;

/** Exchanges the blocks, including block entity data, at two position iotas. */
public final class SwapBlocksAction implements SpellAction {
    private static final long COST = 4 * MediaConstants.SHARD_UNIT;
    private static final int UPDATE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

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
        Vec3 firstVec = OperatorUtils.getVec3(args, 0, getArgc());
        Vec3 secondVec = OperatorUtils.getVec3(args, 1, getArgc());
        BlockPos first = checkedPos(env, firstVec);
        BlockPos second = checkedPos(env, secondVec);
        ServerLevel level = env.getWorld();
        assertSwappable(level, first);
        assertSwappable(level, second);

        return new Result(new SwapBlocksSpell(first, second), COST,
                List.of(ParticleSpray.cloud(Vec3.atCenterOf(first), 2, 10),
                        ParticleSpray.cloud(Vec3.atCenterOf(second), 2, 10)), 0);
    }

    private static BlockPos checkedPos(CastingEnvironment env, Vec3 vec) {
        env.assertVecInWorld(vec);
        env.assertVecInRange(vec);
        BlockPos pos = BlockPos.containing(vec);
        if (!env.getWorld().isLoaded(pos) || !env.canEditBlockAt(pos))
            throw new MishapBadLocation(vec, "forbidden");
        return pos;
    }

    private static void assertSwappable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getDestroySpeed(level, pos) < 0
                || (!state.isAir() && !TierSortingRegistry.isCorrectTierForDrops(Tiers.NETHERITE, state)))
            throw new MishapBadBlock(pos, Component.translatable("hex_ranthought.mishap.swappable_block"));
    }

    private static CompoundTag blockEntityTag(ServerLevel level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity == null ? null : entity.saveWithFullMetadata();
    }

    private static void restoreBlockEntity(ServerLevel level, BlockPos pos, BlockState state, CompoundTag tag) {
        if (tag == null) return;
        CompoundTag moved = tag.copy();
        moved.putInt("x", pos.getX());
        moved.putInt("y", pos.getY());
        moved.putInt("z", pos.getZ());
        BlockEntity entity = BlockEntity.loadStatic(pos, state, moved);
        if (entity != null) {
            level.setBlockEntity(entity);
            entity.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private record SwapBlocksSpell(BlockPos first, BlockPos second) implements RenderedSpell {
        @Override public void cast(CastingEnvironment env) {
            ServerLevel level = env.getWorld();
            if (first.equals(second) || !level.isLoaded(first) || !level.isLoaded(second) || level.isDebug()
                    || !env.canEditBlockAt(first) || !env.canEditBlockAt(second)) return;
            BlockState firstState = level.getBlockState(first);
            BlockState secondState = level.getBlockState(second);
            if (firstState.getDestroySpeed(level, first) < 0 || secondState.getDestroySpeed(level, second) < 0
                    || (!firstState.isAir() && !TierSortingRegistry.isCorrectTierForDrops(Tiers.NETHERITE, firstState))
                    || (!secondState.isAir() && !TierSortingRegistry.isCorrectTierForDrops(Tiers.NETHERITE, secondState))) return;

            CompoundTag firstTag = blockEntityTag(level, first);
            CompoundTag secondTag = blockEntityTag(level, second);
            // Detach inventories before onRemove runs; otherwise chests can drop their contents.
            if (firstTag != null) level.removeBlockEntity(first);
            if (secondTag != null) level.removeBlockEntity(second);
            if (!firstState.equals(secondState)) {
                level.setBlock(first, secondState, UPDATE_FLAGS);
                level.setBlock(second, firstState, UPDATE_FLAGS);
            }
            restoreBlockEntity(level, first, secondState, secondTag);
            restoreBlockEntity(level, second, firstState, firstTag);
            level.updateNeighborsAt(first, secondState.getBlock());
            level.updateNeighborsAt(second, firstState.getBlock());
        }

        @Override public CastingImage cast(CastingEnvironment env, CastingImage image) {
            return RenderedSpell.DefaultImpls.cast(this, env, image);
        }
    }
}
