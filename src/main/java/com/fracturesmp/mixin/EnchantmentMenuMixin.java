package com.fracturesmp.mixin;

import com.fracturesmp.weapon.SmashRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {

    @Shadow
    @Final
    private Container enchantSlots;

    // A mace with the Smash imbue can't be enchanted at the table.
    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void fracture$noEnchantSmash(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        if (SmashRules.isSmashMace(enchantSlots.getItem(0))) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(Component.literal("A Smash mace can't be enchanted."), true);
            }
            cir.setReturnValue(false);
        }
    }
}