package com.fracturesmp.mixin;

import com.fracturesmp.FractureConfig;
import com.fracturesmp.weapon.Imbues;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityHunterMixin {

    // A Hunter deals extra damage to their prey.
    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
    private void fracture$hunterBonus(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (!(source.getEntity() instanceof ServerPlayer hunter)) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!Imbues.isHunterPrey(hunter, self)) {
            return;
        }
        int percent = FractureConfig.get("imbue_hunter_bonus_percent");
        if (percent > 0) {
            cir.setReturnValue(cir.getReturnValue() * (1.0f + percent / 100.0f));
        }
    }
}