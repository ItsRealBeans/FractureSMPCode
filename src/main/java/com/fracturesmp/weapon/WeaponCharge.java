package com.fracturesmp.weapon;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Tracks how long a player has held their current weapon. Imbues need a short charge-up. */
public final class WeaponCharge {

    // How long a weapon must be held before its imbue works, in ticks (20 = 1 second).
    public static final int DELAY_TICKS = 20;

    private static final class Hold {
        final ItemStack stack;
        final int start;

        Hold(ItemStack stack, int start) {
            this.stack = stack;
            this.start = start;
        }
    }

    // Per player: what they are holding and when they started holding it.
    private static final Map<UUID, Hold> HOLDS = new ConcurrentHashMap<>();

    private WeaponCharge() {
    }

    /** Call every tick for each player. Restarts the charge when the held item changes. */
    public static void tick(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        Hold hold = HOLDS.get(player.getUUID());
        if (hold == null || hold.stack != held || player.tickCount < hold.start) {
            HOLDS.put(player.getUUID(), new Hold(held, player.tickCount));
        }
    }

    /** True once the current weapon has been held for the full charge time. */
    public static boolean isArmed(ServerPlayer player) {
        Hold hold = HOLDS.get(player.getUUID());
        return hold != null
                && hold.stack == player.getMainHandItem()
                && player.tickCount - hold.start >= DELAY_TICKS;
    }
}