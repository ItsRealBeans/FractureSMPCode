package com.fracturesmp.weapon;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Keeps weapon cooldowns on screen, and sparks the weapon while it is charging or ready. */
public final class CooldownHud {

    // Spark colours (red, green, blue as hex), one per imbue.
    private static final int SURGE_COLOR = 0xAEB8C8;
    private static final int SMASH_COLOR = 0x1FE0C8;
    private static final int STUN_COLOR = 0x55C8FF;
    private static final int STATIC_COLOR = 0xFFE933;
    private static final int WHITE = 0xFFFFFF;

    // Sparks each refresh (every 5 ticks): while charging, and once fully charged.
    private static final int CHARGING_SPARKS = 1;
    private static final int ARMED_COLOR_SPARKS = 2;
    private static final int ARMED_WHITE_SPARKS = 2;
    private static final float SPARK_SIZE = 0.9f;

    // Players whose held weapon was cooling down on the last check.
    private static final Set<UUID> WAS_COOLING = ConcurrentHashMap.newKeySet();

    private CooldownHud() {
    }

    public static void tick(ServerPlayer player) {
        if (player.tickCount % 5 != 0) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        String name;
        int left;
        int color;
        if (ImbueRules.hasSurge(held)) {
            name = "Surge";
            left = ImbueRules.surgeSecondsLeft(player);
            color = SURGE_COLOR;
        } else if (SmashRules.isSmashMace(held)) {
            name = "Smash";
            left = Imbues.smashSecondsLeft(player);
            color = SMASH_COLOR;
        } else if (Imbues.hasStun(held)) {
            name = "Stun";
            left = Imbues.stunSecondsLeft(player);
            color = STUN_COLOR;
        } else if (Imbues.hasStatic(held)) {
            name = "Static";
            left = Imbues.staticSecondsLeft(player);
            color = STATIC_COLOR;
        } else {
            WAS_COOLING.remove(player.getUUID());
            return;
        }

        if (left > 0) {
            WAS_COOLING.add(player.getUUID());
            player.sendSystemMessage(Component.literal(name + " recharging: " + left + "s"), true);
        } else {
            if (WAS_COOLING.remove(player.getUUID())) {
                player.sendSystemMessage(Component.literal(name + " ready!"), true);
            }
            sparks(player, color);
        }
    }

    /** Sparks at the weapon hand: faint while charging, colour and white once fully charged. */
    private static void sparks(ServerPlayer player, int color) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        double yaw = Math.toRadians(player.getYRot());
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double rightX = -Math.cos(yaw);
        double rightZ = -Math.sin(yaw);
        double x = player.getX() + forwardX * 0.6 + rightX * 0.4;
        double y = player.getY() + player.getBbHeight() * 0.6;
        double z = player.getZ() + forwardZ * 0.6 + rightZ * 0.4;

        if (WeaponCharge.isArmed(player)) {
            level.sendParticles(new DustParticleOptions(color, SPARK_SIZE),
                    x, y, z, ARMED_COLOR_SPARKS, 0.12, 0.2, 0.12, 0.0);
            level.sendParticles(new DustParticleOptions(WHITE, SPARK_SIZE),
                    x, y, z, ARMED_WHITE_SPARKS, 0.12, 0.2, 0.12, 0.0);
        } else {
            level.sendParticles(new DustParticleOptions(color, SPARK_SIZE * 0.7f),
                    x, y, z, CHARGING_SPARKS, 0.1, 0.15, 0.1, 0.0);
        }
    }
}