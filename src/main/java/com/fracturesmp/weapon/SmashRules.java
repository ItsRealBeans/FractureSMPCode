package com.fracturesmp.weapon;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Small shared check: is this a mace carrying the Smash imbue? */
public final class SmashRules {

    private SmashRules() {
    }

    public static boolean isSmashMace(ItemStack stack) {
        return stack != null
                && !stack.isEmpty()
                && stack.getItem() == Items.MACE
                && "smash".equals(WeaponWear.getImbue(stack));
    }
}