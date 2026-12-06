package com.fracturesmp.mixin;

import com.fracturesmp.weapon.ImbueRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntitySurgeMixin {

    @Shadow
    protected Vec3 stuckSpeedMultiplier;

    // Wipe any "stuck" slowdown before it can zero the lunge's speed.
    @Inject(method = "move", at = @At("HEAD"))
    private void fracture$clearStuck(MoverType type, Vec3 movement, CallbackInfo ci) {
        if (ImbueRules.isSurging((Entity) (Object) this)) {
            this.stuckSpeedMultiplier = Vec3.ZERO;
        }
    }

    // Cobwebs, sweet berry bushes, powder snow and similar "stick" the player.
    @Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
    private void fracture$noSticking(BlockState state, Vec3 multiplier, CallbackInfo ci) {
        if (ImbueRules.isSurging((Entity) (Object) this)) {
            ci.cancel();
        }
    }

    // Honey and soul sand slow the player through the block's speed factor.
    @Inject(method = "getBlockSpeedFactor", at = @At("HEAD"), cancellable = true)
    private void fracture$noSpeedFactor(CallbackInfoReturnable<Float> cir) {
        if (ImbueRules.isSurging((Entity) (Object) this)) {
            cir.setReturnValue(1.0F);
        }
    }
}