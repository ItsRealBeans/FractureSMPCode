package com.fracturesmp.weapon;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Grants the FractureSMP achievements. */
public final class Achievements {

    // Every ancient imbue. Add "overload" and "explosive" here when those imbues exist.
    private static final List<String> ANCIENT_IMBUES =
            List.of("hunter", "stun", "smash", "surge", "static", "overload", "tremor");

    private Achievements() {
    }

    /** The advancement file name for an imbue ("" if it has none, like Fire). */
    private static String advancementFor(String imbue) {
        return switch (imbue) {
            case "hunter" -> "blood_for_the_blood_god";
            case "stun" -> "the_new_ice_age";
            case "smash" -> "metric_ton";
            case "surge" -> "terminal_velocity";
            case "static" -> "high_voltage";
            case "overload" -> "justice";
            case "tremor" -> "magnitude_100";
            default -> "";
        };
    }

    /** Called when a player takes a freshly imbued weapon out of the Forge. */
    public static void grantImbue(ServerPlayer player, String imbue) {
        String name = advancementFor(imbue);
        if (!name.isEmpty()) {
            grant(player, name, "get_gem");
        }
    }

    private static void grant(ServerPlayer player, String name, String criterion) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        AdvancementHolder holder = server.getAdvancements()
                .get(Identifier.fromNamespaceAndPath("fracturesmp", name));
        if (holder != null) {
            player.getAdvancements().award(holder, criterion);
        }
    }

    /** Once a second: does this player carry a working weapon with every ancient imbue? */
    public static void tick(ServerPlayer player) {
        if (player.tickCount % 20 != 0) {
            return;
        }
        Set<String> found = new HashSet<>();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (WeaponWear.isWeapon(stack) && !WeaponWear.isFractured(stack)) {
                String imbue = WeaponWear.getImbue(stack);
                if (ANCIENT_IMBUES.contains(imbue)) {
                    found.add(imbue);
                }
            }
        }
        if (found.containsAll(ANCIENT_IMBUES)) {
            grant(player, "split_the_world", "get_all");

            
        }
    }
}
