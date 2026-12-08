package com.fracturesmp.mixin;

import com.fracturesmp.FractureConfig;
import com.fracturesmp.strain.StrainManager;
import com.fracturesmp.strain.StrainTier;
import com.fracturesmp.weapon.Overload;
import com.fracturesmp.weapon.WeaponWear;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float fracture$reduceHealing(float amount) {
        if ((Object) this instanceof ServerPlayer player) {
            StrainTier tier = StrainManager.get(player.getUUID()).getTier();
            int cut = tier.healingCutPercent();
            if (cut > 0) {
                return amount * (100 - cut) / 100.0F;
            }
        }
        return amount;
    }

    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
    private void fracture$adjustDamage(DamageSource source, float amount,
                                       CallbackInfoReturnable<Float> cir) {
        float result = cir.getReturnValueF();

        // Victim's Strain: take extra damage.
        if ((Object) this instanceof ServerPlayer player) {
            StrainTier tier = StrainManager.get(player.getUUID()).getTier();
            int extra = tier.extraDamagePercent();
            if (extra > 0) {
                result = result * (100 + extra) / 100.0F;
            }
        }

        // Attacker's weapon is Fractured: deal less damage.
        if (source.isDirect() && source.getEntity() instanceof ServerPlayer attacker) {
            ItemStack weapon = attacker.getMainHandItem();
            if (WeaponWear.isWeapon(weapon) && WeaponWear.isFractured(weapon)) {
                int cut = FractureConfig.get("weapon_fracture_damage_cut");
                result = result * (100 - cut) / 100.0F;
            }
        }

        // Arrows: a Fractured bow or crossbow cuts damage, an Overloaded crossbow adds it.
        if (source.getDirectEntity() instanceof AbstractArrow arrow
                && source.getEntity() instanceof ServerPlayer) {
            ItemStack fired = arrow.getWeaponItem();
            if (WeaponWear.isRanged(fired) && WeaponWear.isFractured(fired)) {
                int cut = FractureConfig.get("weapon_fracture_damage_cut");
                result = result * (100 - cut) / 100.0F;
            }
            int bonus = Overload.damagePercent(fired);
            if (bonus > 0) {
                result = result * (100 + bonus) / 100.0F;
            }
        }

        cir.setReturnValue(result);
    }
}