package com.fracturesmp.mixin;

import com.fracturesmp.FractureConfig;
import com.fracturesmp.weapon.ImbueRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntitySurgeMixin {

    // The player's motion just before Lunge fires (only remembered for a Surge spear).
    @Unique
    private Vec3 fracture$motionBefore = null;

    @Inject(method = "postPiercingAttack", at = @At("HEAD"))
    private void fracture$surgeStart(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof ServerPlayer player && ImbueRules.hasSurge(player.getMainHandItem())) {
            fracture$motionBefore = self.getDeltaMovement();
        } else {
            fracture$motionBefore = null;
        }
    }

    // After Lunge has launched the player: boost it, and start the slowdown-free window.
    @Inject(method = "postPiercingAttack", at = @At("RETURN"))
    private void fracture$surgeEnd(CallbackInfo ci) {
        if (fracture$motionBefore == null) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        Vec3 gained = self.getDeltaMovement().subtract(fracture$motionBefore);
        fracture$motionBefore = null;

        // No launch means this spear has no Lunge, so there is nothing to boost.
        if (gained.lengthSqr() <= 0) {
            return;
        }
        // Surge has a cooldown.
        if (self instanceof ServerPlayer player && !ImbueRules.trySurge(player)) {
            return;
        }

        int percent = FractureConfig.get("imbue_spear_surge_percent");
        if (percent > 0) {
            self.addDeltaMovement(gained.scale(percent / 100.0));
            self.hurtMarked = true;
            self.needsSync = true;
        }
        ImbueRules.startSurging(self, FractureConfig.get("imbue_spear_surge_free_seconds"));
    }

    // While surging, water and lava don't slow the player down.
    @Inject(method = "shouldTravelInFluid", at = @At("HEAD"), cancellable = true)
    private void fracture$freeFluid(FluidState state, CallbackInfoReturnable<Boolean> cir) {
        if (ImbueRules.isSurging((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}