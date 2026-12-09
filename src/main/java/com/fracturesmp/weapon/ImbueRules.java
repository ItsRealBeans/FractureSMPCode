package com.fracturesmp.weapon;

import com.fracturesmp.FractureConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Which imbue may go on which weapon, plus the Surge cooldown and marker. */
public final class ImbueRules {

    // A hidden Dolphin's Grace at this level means "this player is mid-Surge".
    private static final int SURGE_MARKER_AMPLIFIER = 4;

    // Per player: the world time when they last used a Surge.
    private static final Map<UUID, Long> LAST_SURGE = new ConcurrentHashMap<>();

    private ImbueRules() {
    }

    public static boolean isMace(ItemStack stack) {
        return stack.getItem() == Items.MACE;
    }

    public static boolean isTrident(ItemStack stack) {
        return stack.getItem() == Items.TRIDENT;
    }

    public static boolean isSword(ItemStack stack) {
        return stack.is(holder -> holder.is(ItemTags.SWORDS));
    }

    public static boolean isAxe(ItemStack stack) {
        return stack.is(holder -> holder.is(ItemTags.AXES));
    }

    public static boolean isSpear(ItemStack stack) {
        return stack.is(holder -> holder.is(ItemTags.SPEARS));
    }

    /** Can this imbue go on this weapon? */
    public static boolean canApply(String imbue, ItemStack weapon) {
        if (isMace(weapon)) {
            return "smash".equals(imbue);
        }
        return switch (imbue) {
            case "smash" -> false;
            case "hunter" -> isSword(weapon);
            case "stun" -> isAxe(weapon);
            case "surge" -> isSpear(weapon);
            case "static" -> isTrident(weapon);
            case "overload" -> isCrossbow(weapon);
            case "tremor" -> isBow(weapon);
            default -> true;
        };
    }
    
    public static boolean isBow(ItemStack stack) {
        return stack.getItem() == Items.BOW;
    }

    /** True for a working (unfractured) spear carrying the Surge imbue. */
    public static boolean hasSurge(ItemStack stack) {
        return isSpear(stack)
                && !WeaponWear.isFractured(stack)
                && "surge".equals(WeaponWear.getImbue(stack));
    }

    public static boolean isCrossbow(ItemStack stack) {
        return stack.getItem() == Items.CROSSBOW;
    }

    /** Whole seconds of Surge cooldown left (0 = ready). */
    public static int surgeSecondsLeft(ServerPlayer player) {
        long cooldownTicks = FractureConfig.get("imbue_spear_surge_cooldown_seconds") * 20L;
        long now = player.level().getGameTime();
        Long last = LAST_SURGE.get(player.getUUID());
        if (last == null || now < last || now - last >= cooldownTicks) {
            return 0;
        }
        return (int) ((cooldownTicks - (now - last) + 19) / 20);
    }

    /** Asks whether this player may Surge now. If yes, starts the cooldown. */
    public static boolean trySurge(ServerPlayer player) {
        // The spear must have been held long enough first.
        if (!WeaponCharge.isArmed(player)) {
            return false;
        }
        if (surgeSecondsLeft(player) > 0) {
            return false;
        }
        LAST_SURGE.put(player.getUUID(), player.level().getGameTime());
        return true;
    }

    /** Starts the slowdown-free window. */
    public static void startSurging(LivingEntity entity, int seconds) {
        entity.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE,
                seconds * 20, SURGE_MARKER_AMPLIFIER, true, false, false));
    }

    /** True while this entity is inside a Surge's slowdown-free window. */
    public static boolean isSurging(Entity entity) {
        if (entity instanceof LivingEntity living) {
            MobEffectInstance marker = living.getEffect(MobEffects.DOLPHINS_GRACE);
            return marker != null && marker.getAmplifier() == SURGE_MARKER_AMPLIFIER;
        }
        return false;
    }
}