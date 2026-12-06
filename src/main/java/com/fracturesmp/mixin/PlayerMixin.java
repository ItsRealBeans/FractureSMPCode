package com.fracturesmp.mixin;

import com.fracturesmp.FractureConfig;
import com.fracturesmp.weapon.Imbues;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {

    // The real fall distance, remembered only if we changed it for this swing.
    @Unique
    private double fracture$savedFall = -1;

    // Start of a swing: a Smash mace pretends the player has fallen a few blocks.
    @Inject(method = "attack", at = @At("HEAD"))
    private void fracture$smashStart(Entity target, CallbackInfo ci) {
        fracture$savedFall = -1;
        Player self = (Player) (Object) this;
        if (!(self instanceof ServerPlayer player)) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!Imbues.hasSmash(weapon)) {
            return;
        }
        double fake = FractureConfig.get("imbue_smash_fall_blocks");
        // Only when not already falling far enough, and only if the cooldown allows it.
        if (player.fallDistance < fake && Imbues.trySmash(player)) {
            fracture$savedFall = player.fallDistance;
            player.fallDistance = fake;
        }
    }

    // End of the swing: put the real fall distance back (never leave a fake fall behind).
    @Inject(method = "attack", at = @At("RETURN"))
    private void fracture$smashEnd(Entity target, CallbackInfo ci) {
        if (fracture$savedFall >= 0) {
            Player self = (Player) (Object) this;
            self.fallDistance = Math.min(self.fallDistance, fracture$savedFall);
            fracture$savedFall = -1;
        }
    }
}