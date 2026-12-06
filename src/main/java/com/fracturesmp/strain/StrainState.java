package com.fracturesmp.strain;

import com.fracturesmp.FractureConfig;

public class StrainState {
    private int strain = 0;
    private int ticksSinceDamage = 0;

    public int getStrain() {
        return strain;
    }

    public StrainTier getTier() {
        return StrainTier.forStrain(strain);
    }

    public void setStrain(int value) {
        strain = Math.max(0, Math.min(100, value));
    }

    public void reduce(int amount) {
        setStrain(strain - amount);
    }

    public void reset() {
        strain = 0;
        ticksSinceDamage = 0;
    }

    /** Called when this player takes damage. hp = half-hearts of damage. */
    public void addDamage(float hp) {
        int gained = Math.max(1, Math.round(hp * FractureConfig.get("strain_per_hp")));
        setStrain(strain + gained);
        ticksSinceDamage = 0;
    }

    /** Called when this player hits someone: keeps them "in combat". */
    public void touchCombat() {
        ticksSinceDamage = 0;
    }

    /** Called once per game tick (20 times a second). */
    public void tick() {
        if (ticksSinceDamage < 1_000_000) {
            ticksSinceDamage++;
        }
        if (strain <= 0) {
            return;
        }
        int fullResetTicks = FractureConfig.get("full_reset_seconds") * 20;
        int recoveryDelayTicks = FractureConfig.get("recovery_delay_seconds") * 20;
        if (ticksSinceDamage >= fullResetTicks) {
            strain = 0;
            return;
        }
        if (ticksSinceDamage >= recoveryDelayTicks && ticksSinceDamage % 20 == 0) {
            setStrain(strain - FractureConfig.get("recovery_per_second"));
        }
    }
}