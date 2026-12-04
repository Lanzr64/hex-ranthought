package com.lanzr.hexranthought.mixin;

import com.lanzr.hexranthought.entities.LightningRodStuck;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LightningRodStuckMixin implements LightningRodStuck {
    @Unique private static final EntityDataAccessor<Integer> HEX_RANTHOUGHT$ROD_COUNT =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.INT);
    @Unique private int hex_ranthought$removeRodTime;

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void hex_ranthought$defineRodCount(CallbackInfo ci) {
        hex_ranthought$data().define(HEX_RANTHOUGHT$ROD_COUNT, 0);
    }

    @Override public int hex_ranthought$getStuckRodCount() {
        return hex_ranthought$data().get(HEX_RANTHOUGHT$ROD_COUNT);
    }

    @Override public void hex_ranthought$addStuckRod() {
        int count = hex_ranthought$getStuckRodCount();
        hex_ranthought$data().set(HEX_RANTHOUGHT$ROD_COUNT, Math.min(count + 1, 16));
        hex_ranthought$removeRodTime = 0;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void hex_ranthought$tickRods(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide) return;
        int count = hex_ranthought$getStuckRodCount();
        if (count <= 0) return;
        if (hex_ranthought$removeRodTime <= 0)
            hex_ranthought$removeRodTime = 20 * (30 - count);
        if (--hex_ranthought$removeRodTime <= 0)
            hex_ranthought$data().set(HEX_RANTHOUGHT$ROD_COUNT, count - 1);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void hex_ranthought$saveRods(CompoundTag tag, CallbackInfo ci) {
        tag.putInt("HexRanthoughtStuckRods", hex_ranthought$getStuckRodCount());
        tag.putInt("HexRanthoughtRemoveRodTime", hex_ranthought$removeRodTime);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void hex_ranthought$loadRods(CompoundTag tag, CallbackInfo ci) {
        hex_ranthought$data().set(HEX_RANTHOUGHT$ROD_COUNT,
                Math.max(0, Math.min(16, tag.getInt("HexRanthoughtStuckRods"))));
        hex_ranthought$removeRodTime = Math.max(0, tag.getInt("HexRanthoughtRemoveRodTime"));
    }

    @Unique private SynchedEntityData hex_ranthought$data() {
        return ((LivingEntity) (Object) this).getEntityData();
    }
}
