package com.fracturesmp;

import com.fracturesmp.strain.StrainManager;
import com.fracturesmp.strain.StrainTier;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class StrainEffects {

    private static final Map<UUID, StrainTier> LAST = new ConcurrentHashMap<>();

    private StrainEffects() {
    }

    /** Call once per tick per player. Reacts when the tier changes. */
    public static void update(ServerPlayer player) {
        StrainTier tier = StrainManager.get(player.getUUID()).getTier();
        StrainTier previous = LAST.put(player.getUUID(), tier);

        if (previous != null && previous != tier) {
            if (tier.ordinal() > previous.ordinal()) {
                worse(player, tier);
            } else {
                better(player, tier);
            }
        }

        // Ongoing sparks while Shattered or Fractured (every half second).
        if (tier.ordinal() >= StrainTier.SHATTER.ordinal() && player.tickCount % 10 == 0) {
            ServerLevel level = player.level();
            int count = tier == StrainTier.FRACTURE ? 6 : 3;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ(),
                    count, 0.3, 0.5, 0.3, 0.05);
        }
    }

    /** Plays a sound for the player themselves AND for anyone nearby. */
    public static void sound(ServerPlayer player, SoundEvent event, float volume, float pitch) {
        // Nearby players hear it (Minecraft skips the player themselves here).
        player.playSound(event, volume, pitch);
        // Send it to the player directly so they hear it too.
        player.connection.send(new ClientboundSoundPacket(
                Holder.direct(event), SoundSource.PLAYERS,
                player.getX(), player.getY(), player.getZ(),
                volume, pitch, player.getRandom().nextLong()));
    }

    private static void worse(ServerPlayer player, StrainTier tier) {
        player.sendSystemMessage(Component.literal("Strain: " + tier.displayName), true);

        ServerLevel level = player.level();
        double x = player.getX();
        double y = player.getY() + player.getBbHeight() * 0.5;
        double z = player.getZ();

        switch (tier) {
            case CRACKED -> {
                sound(player, SoundEvents.AMETHYST_BLOCK_BREAK, 1.0f, 1.0f);
                level.sendParticles(ParticleTypes.CRIT, x, y, z, 10, 0.3, 0.5, 0.3, 0.1);
            }
            case BROKEN -> {
                sound(player, SoundEvents.GLASS_BREAK, 1.0f, 0.9f);
                level.sendParticles(ParticleTypes.CRIT, x, y, z, 25, 0.4, 0.6, 0.4, 0.2);
            }
            case SHATTER -> {
                sound(player, SoundEvents.SHIELD_BREAK.value(), 1.0f, 0.8f);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 40, 0.5, 0.7, 0.5, 0.2);
            }
            case FRACTURE -> {
                sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 1.4f);
                sound(player, SoundEvents.DECORATED_POT_SHATTER, 1.0f, 1.0f);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 80, 0.6, 0.8, 0.6, 0.3);
                level.sendParticles(ParticleTypes.CRIT, x, y, z, 40, 0.6, 0.8, 0.6, 0.3);
            }
            default -> {
            }
        }

        // Warn nearby players when someone reaches Shatter or Fracture.
        if (tier == StrainTier.SHATTER || tier == StrainTier.FRACTURE) {
            Component warning = Component.literal(
                    player.getPlainTextName() + " has reached " + tier.displayName.toUpperCase() + "!");
            for (ServerPlayer other : level.players()) {
                if (other != player && other.distanceTo(player) <= 48.0f) {
                    other.sendSystemMessage(warning, true);
                }
            }
        }
    }

    private static void better(ServerPlayer player, StrainTier tier) {
        player.sendSystemMessage(Component.literal("Strain eased: " + tier.displayName), true);
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.2f);
        player.level().sendParticles(ParticleTypes.HAPPY_VILLAGER,
                player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ(),
                8, 0.3, 0.5, 0.3, 0.0);
    }

    /** Played when a Fractured Gem is used. */
    public static void relief(ServerPlayer player, int amount) {
        sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.5f);
        player.level().sendParticles(ParticleTypes.END_ROD,
                player.getX(), player.getY() + player.getBbHeight() * 0.5, player.getZ(),
                15, 0.3, 0.5, 0.3, 0.05);
        player.sendSystemMessage(Component.literal("Fractured Gem: Strain -" + amount + "%"), true);
    }
}