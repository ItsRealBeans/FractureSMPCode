package com.fracturesmp.strain;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class StrainDisplay {
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();
    private static final Identifier SPEED_ID =
            Identifier.fromNamespaceAndPath("fracturesmp", "strain_speed");

    private StrainDisplay() {
    }

    /** Called every tick for every online player. */
    public static void update(ServerPlayer player) {
        StrainState state = StrainManager.get(player.getUUID());
        StrainTier tier = state.getTier();

        ServerBossEvent bar = BARS.get(player.getUUID());
        if (bar == null) {
            bar = new ServerBossEvent(UUID.randomUUID(), Component.literal(""),
                    BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
            BARS.put(player.getUUID(), bar);
        }
        // After respawning the player is a new object, so re-attach the bar.
        if (!bar.getPlayers().contains(player)) {
            bar.removeAllPlayers();
            bar.addPlayer(player);
        }

        bar.setProgress(state.getStrain() / 100.0F);
        bar.setColor(colorFor(tier));
        bar.setOverlay(overlayFor(tier));
        bar.setName(Component.literal(
                "STRAIN " + state.getStrain() + "% - " + tier.displayName.toUpperCase()));

        applySpeed(player, tier);
    }

    public static void remove(UUID playerId) {
        ServerBossEvent bar = BARS.remove(playerId);
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }

    private static BossEvent.BossBarColor colorFor(StrainTier tier) {
        return switch (tier) {
            case STABLE -> BossEvent.BossBarColor.GREEN;
            case CRACKED -> BossEvent.BossBarColor.YELLOW;
            case BROKEN -> BossEvent.BossBarColor.PINK;
            case SHATTER -> BossEvent.BossBarColor.PURPLE;
            case FRACTURE -> BossEvent.BossBarColor.RED;
        };
    }

    // Each tier uses a different bar style. The resource pack draws the cracks
    // for that tier over the bar, so a higher tier shows more cracks.
    private static BossEvent.BossBarOverlay overlayFor(StrainTier tier) {
        return switch (tier) {
            case STABLE -> BossEvent.BossBarOverlay.PROGRESS;
            case CRACKED -> BossEvent.BossBarOverlay.NOTCHED_6;
            case BROKEN -> BossEvent.BossBarOverlay.NOTCHED_10;
            case SHATTER -> BossEvent.BossBarOverlay.NOTCHED_12;
            case FRACTURE -> BossEvent.BossBarOverlay.NOTCHED_20;
        };
    }

    private static void applySpeed(ServerPlayer player, StrainTier tier) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (tier.speedBonus > 0) {
            AttributeModifier existing = speed.getModifier(SPEED_ID);
            if (existing == null || existing.amount() != tier.speedBonus) {
                speed.addOrUpdateTransientModifier(new AttributeModifier(
                        SPEED_ID, tier.speedBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        } else if (speed.hasModifier(SPEED_ID)) {
            speed.removeModifier(SPEED_ID);
        }
    }
}