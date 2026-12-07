package com.lanzr.hexranthought.mixin;

import at.petrak.hexcasting.common.casting.actions.spells.OpMakePackagedSpell;
import at.petrak.hexcasting.common.items.magic.ItemPackagedHex;
import at.petrak.hexcasting.common.lib.HexItems;
import com.lanzr.hexranthought.HexRanthought;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = OpMakePackagedSpell.class, remap = false)
public abstract class MakePackagedSpellMixin {
    @Inject(method = "_init_$lambda$0", at = @At("RETURN"), cancellable = true)
    private static void hex_ranthought$acceptEchoArtifact(ItemPackagedHex type, ItemStack stack,
                                                         CallbackInfoReturnable<Boolean> result) {
        if (type == HexItems.ARTIFACT && stack.is(HexRanthought.ECHO_ARTIFACT.get())) {
            result.setReturnValue(true);
        }
    }
}
