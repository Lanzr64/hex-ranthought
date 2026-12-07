package com.lanzr.hexranthought.mixin;

import at.petrak.hexcasting.api.casting.eval.env.PackagedItemCastEnv;
import at.petrak.hexcasting.common.items.magic.ItemPackagedHex;
import com.lanzr.hexranthought.items.EchoArtifactItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemPackagedHex.class)
public abstract class PackagedHexCastMixin {
    @Redirect(method = "use", at = @At(value = "NEW", remap = false, target =
            "(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/InteractionHand;)Lat/petrak/hexcasting/api/casting/eval/env/PackagedItemCastEnv;"))
    private PackagedItemCastEnv hex_ranthought$createCastEnvironment(ServerPlayer player, InteractionHand hand) {
        if ((Object) this instanceof EchoArtifactItem echo) return echo.createCastEnvironment(player, hand);
        return new PackagedItemCastEnv(player, hand);
    }
}
