package com.fracturesmp.strain;

import com.fracturesmp.FractureConfig;

public enum StrainTier {
    STABLE("Stable", 0, "", "", 0.0),
    CRACKED("Cracked", 25, "healing_cut_cracked", "", 0.0),
    BROKEN("Broken", 50, "healing_cut_broken", "extra_damage_broken", 0.0),
    SHATTER("Shatter", 75, "healing_cut_shatter", "extra_damage_shatter", 0.03),
    FRACTURE("Fracture", 100, "healing_cut_fracture", "extra_damage_fracture", 0.05);

    public final String displayName;
    public final int minStrain;
    public final double speedBonus;
    private final String healingKey;
    private final String damageKey;

    StrainTier(String displayName, int minStrain, String healingKey,
               String damageKey, double speedBonus) {
        this.displayName = displayName;
        this.minStrain = minStrain;
        this.healingKey = healingKey;
        this.damageKey = damageKey;
        this.speedBonus = speedBonus;
    }

    /** Percent less healing at this tier (0 if the feature is off). */
    public int healingCutPercent() {
        if (healingKey.isEmpty() || FractureConfig.get("healing_penalty") != 1) {
            return 0;
        }
        return FractureConfig.get(healingKey);
    }

    /** Percent more damage taken at this tier (0 if the feature is off). */
    public int extraDamagePercent() {
        if (damageKey.isEmpty() || FractureConfig.get("extra_damage") != 1) {
            return 0;
        }
        return FractureConfig.get(damageKey);
    }

    public static StrainTier forStrain(int strain) {
        StrainTier result = STABLE;
        for (StrainTier tier : values()) {
            if (strain >= tier.minStrain) {
                result = tier;
            }
        }
        return result;
    }
}