package com.fracturesmp.mixin;

import com.fracturesmp.weapon.SmashRules;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {

    // The anvil won't produce an enchanted result from a Smash mace.
    @Inject(method = "createResult", at = @At("RETURN"))
    private void fracture$noEnchantSmash(CallbackInfo ci) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        ItemStack left = menu.getSlot(0).getItem();
        ItemStack result = menu.getSlot(2).getItem();
        if (SmashRules.isSmashMace(left) && result.isEnchanted()) {
            menu.getSlot(2).set(ItemStack.EMPTY);
            menu.broadcastChanges();
        }
    }
}