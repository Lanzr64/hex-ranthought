package com.lanzr.hexranthought.items;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

public final class KatanaItem extends SwordItem {
    private static final String DRAWN = "Drawn";

    public KatanaItem() {
        super(Tiers.IRON, 3, -2.4F, new Properties());
    }

    public static boolean isDrawn(ItemStack stack) {
        return stack.getItem() instanceof KatanaItem && stack.hasTag() && stack.getTag().getBoolean(DRAWN);
    }

    static void setDrawn(ItemStack stack, boolean drawn) {
        if (drawn) {
            stack.getOrCreateTag().putBoolean(DRAWN, true);
        } else {
            stack.removeTagKey(DRAWN);
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }
}
