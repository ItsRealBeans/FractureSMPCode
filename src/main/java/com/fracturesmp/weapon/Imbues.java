package com.fracturesmp.weapon;

import com.fracturesmp.FractureConfig;
import com.fracturesmp.StrainEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** What an imbued weapon does: Stun, Hunter and Static on hit, Fire while held, Smash on a swing. */
public final class Imbues {

    /** A Hunter's marked target and when it was last hit. */
    private static final class Prey {
        final LivingEntity entity;
        long lastHit;

        Prey(LivingEntity entity, long lastHit) {
            this.entity = entity;
            this.lastHit = lastHit;
        }
    }

    // Per attacker: the tick (on their own clock) when they last triggered a Stun.
    private static final Map<UUID, Integer> LAST_STUN = new ConcurrentHashMap<>();
    // Per attacker: the world time when they last used a Smash.
    private static final Map<UUID, Long> LAST_SMASH = new ConcurrentHashMap<>();
    // Per attacker: the world time when they last triggered a Static chain.
    private static final Map<UUID, Long> LAST_STATIC = new ConcurrentHashMap<>();
    // Per hunter: their current prey.
    private static final Map<UUID, Prey> PREY = new ConcurrentHashMap<>();

    // True while a Static chain is dealing damage, so its own hits can't start another chain.
    private static boolean chaining = false;

    // Spark colour of Static's lightning (hex red, green, blue).
    private static final int STATIC_COLOR = 0xFFE933;

    // Static's damage type (data/fracturesmp/damage_type/static.json): ignores armor.
    private static final ResourceKey<DamageType> STATIC_DAMAGE = ResourceKey.create(
            Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("fracturesmp", "static"));

    private Imbues() {
    }

    /** True while a Static chain is dealing its damage. Other code can ignore those hits. */
    public static boolean isChaining() {
        return chaining;
    }

    /** True if this is a working (unfractured) weapon with the given imbue. */
    private static boolean hasImbue(ItemStack weapon, String imbue) {
        return WeaponWear.isWeapon(weapon)
                && !WeaponWear.isFractured(weapon)
                && imbue.equals(WeaponWear.getImbue(weapon));
    }

    // ---- Smash -----------------------------------------------------------

    /** True for a working mace imbued with Smash. */
    public static boolean hasSmash(ItemStack weapon) {
        return weapon.getItem() == Items.MACE && hasImbue(weapon, "smash");
    }

    /**
     * Asks whether this player may use a Smash right now. If yes, starts the cooldown.
     * If not, tells them how long is left on the action bar.
     */
    public static boolean trySmash(ServerPlayer player) {
        // The mace must have been held long enough first.
        if (!WeaponCharge.isArmed(player)) {
            return false;
        }
        long cooldownTicks = FractureConfig.get("imbue_smash_cooldown_seconds") * 20L;
        long now = player.level().getGameTime();
        Long last = LAST_SMASH.get(player.getUUID());
        if (last != null && now >= last && now - last < cooldownTicks) {
            long secondsLeft = (cooldownTicks - (now - last) + 19) / 20;
            player.sendSystemMessage(Component.literal("Smash recharging: " + secondsLeft + "s"), true);
            return false;
        }
        LAST_SMASH.put(player.getUUID(), now);
        return true;
    }

    /** Whole seconds of Smash cooldown left (0 = ready). */
    public static int smashSecondsLeft(ServerPlayer player) {
        long cooldownTicks = FractureConfig.get("imbue_smash_cooldown_seconds") * 20L;
        long now = player.level().getGameTime();
        Long last = LAST_SMASH.get(player.getUUID());
        if (last == null || now < last || now - last >= cooldownTicks) {
            return 0;
        }
        return (int) ((cooldownTicks - (now - last) + 19) / 20);
    }

    // ---- Stun ------------------------------------------------------------

    /** True for a working weapon imbued with Stun. */
    public static boolean hasStun(ItemStack weapon) {
        return hasImbue(weapon, "stun");
    }

    /** Whole seconds of Stun cooldown left (0 = ready). */
    public static int stunSecondsLeft(ServerPlayer player) {
        int cooldownTicks = FractureConfig.get("imbue_stun_cooldown_seconds") * 20;
        int now = player.tickCount;
        Integer last = LAST_STUN.get(player.getUUID());
        if (last == null || now < last || now - last >= cooldownTicks) {
            return 0;
        }
        return (cooldownTicks - (now - last) + 19) / 20;
    }

    // ---- Static ----------------------------------------------------------

    /** True for a working trident imbued with Static. */
    public static boolean hasStatic(ItemStack weapon) {
        return weapon.getItem() == Items.TRIDENT && hasImbue(weapon, "static");
    }

    /** Whole seconds of Static cooldown left (0 = ready). */
    public static int staticSecondsLeft(ServerPlayer player) {
        long cooldownTicks = FractureConfig.get("imbue_static_cooldown_ticks");
        long now = player.level().getGameTime();
        Long last = LAST_STATIC.get(player.getUUID());
        if (last == null || now < last || now - last >= cooldownTicks) {
            return 0;
        }
        return (int) ((cooldownTicks - (now - last) + 19) / 20);
    }

    /** Chain lightning: jumps from the target to the nearest other entity, again and again. */
    private static void staticChain(ServerPlayer attacker, LivingEntity first) {
        if (chaining || !WeaponCharge.isArmed(attacker)) {
            return;
        }
        if (staticSecondsLeft(attacker) > 0) {
            return;
        }
        if (!(first.level() instanceof ServerLevel level)) {
            return;
        }
        LAST_STATIC.put(attacker.getUUID(), level.getGameTime());

        double range = FractureConfig.get("imbue_static_range");
        int jumps = FractureConfig.get("imbue_static_jumps");
        int maxHits = FractureConfig.get("imbue_static_hits_per_target");
        float damage = FractureConfig.get("imbue_static_damage");

        // Damage that ignores armor, credited to the attacker.
        Holder<DamageType> type = level.registryAccess()
                .lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(STATIC_DAMAGE);
        DamageSource source = new DamageSource(type, attacker, attacker);

        Map<LivingEntity, Integer> zaps = new HashMap<>();
        int total = 0;
        chaining = true;
        try {
            LivingEntity current = first;
            for (int i = 0; i < jumps; i++) {
                LivingEntity next = null;
                double best = range * range;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        current.getBoundingBox().inflate(range))) {
                    if (e == current || e == attacker || !e.isAlive() || e.isSpectator()
                            || e instanceof ArmorStand) {
                        continue;
                    }
                    if (zaps.getOrDefault(e, 0) >= maxHits) {
                        continue;
                    }
                    double d = e.distanceToSqr(current);
                    if (d < best) {
                        best = d;
                        next = e;
                    }
                }
                if (next == null) {
                    break;
                }
                zaps.merge(next, 1, Integer::sum);
                arc(level, current, next);
                // Reset the damage cooldown so a second zap on the same target still lands.
                next.invulnerableTime = 0;
                next.hurtServer(level, source, damage);
                total++;
                current = next;
            }
        } finally {
            chaining = false;
        }

        if (total > 0) {
            StrainEffects.sound(attacker, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.3f, 2.0f);
            attacker.sendSystemMessage(Component.literal("Static! x" + total), true);
        }
    }

    /** Draws a jagged line of sparks between two entities, and plays a zap. */
    private static void arc(ServerLevel level, LivingEntity from, LivingEntity to) {
        Vec3 a = from.position().add(0, from.getBbHeight() * 0.5, 0);
        Vec3 b = to.position().add(0, to.getBbHeight() * 0.5, 0);
        Vec3 d = b.subtract(a);
        int steps = Math.max(2, (int) (d.length() * 3));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double x = a.x + d.x * t;
            double y = a.y + d.y * t;
            double z = a.z + d.z * t;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 1, 0.12, 0.12, 0.12, 0.0);
            if (i % 2 == 0) {
                level.sendParticles(new DustParticleOptions(STATIC_COLOR, 1.0f), x, y, z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
        level.playSound(null, b.x, b.y, b.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.2f, 2.0f);
    }

    // ---- Hunter ----------------------------------------------------------

    /** True if this target is the hunter's prey and the hunter is holding a Hunter weapon. */
    public static boolean isHunterPrey(ServerPlayer hunter, LivingEntity target) {
        Prey prey = PREY.get(hunter.getUUID());
        return prey != null
                && prey.entity == target
                && hasImbue(hunter.getMainHandItem(), "hunter");
    }

    private static void hunt(ServerPlayer hunter, LivingEntity target) {
        if (!target.isAlive()) {
            return;
        }
        long now = hunter.level().getGameTime();
        Prey prey = PREY.get(hunter.getUUID());
        boolean noPrey = prey == null || !prey.entity.isAlive() || prey.entity.isRemoved();
        if (noPrey) {
            PREY.put(hunter.getUUID(), new Prey(target, now));
            hunter.sendSystemMessage(Component.literal("Prey marked!"), true);
            StrainEffects.sound(hunter, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.2f, 1.8f);
        } else if (prey.entity == target) {
            prey.lastHit = now;
        }
    }

    /** Drops the mark when it should end, and shows the marker to the hunter. */
    private static void hunterTick(ServerPlayer player) {
        Prey prey = PREY.get(player.getUUID());
        if (prey == null) {
            return;
        }
        long now = player.level().getGameTime();
        long expire = FractureConfig.get("imbue_hunter_expire_seconds") * 20L;
        boolean holding = hasImbue(player.getMainHandItem(), "hunter");
        boolean gone = !prey.entity.isAlive() || prey.entity.isRemoved();
        if (!holding || gone || now - prey.lastHit > expire) {
            PREY.remove(player.getUUID());
            return;
        }
        // The marker: a ring of sparks over the prey's head, visible only to the hunter.
        if (player.tickCount % 4 == 0
                && prey.entity.level() == player.level()
                && player.level() instanceof ServerLevel level) {
            double cx = prey.entity.getX();
            double cz = prey.entity.getZ();
            double y = prey.entity.getY() + prey.entity.getBbHeight() + 0.4;
            double spin = now * 0.3;
            for (int i = 0; i < 3; i++) {
                double a = spin + i * (2 * Math.PI / 3);
                level.sendParticles(player, ParticleTypes.CRIT, true, true,
                        cx + Math.cos(a) * 0.45, y, cz + Math.sin(a) * 0.45,
                        1, 0, 0, 0, 0);
            }
            if (player.tickCount % 20 == 0) {
                level.sendParticles(player, ParticleTypes.ANGRY_VILLAGER, true, true,
                        cx, y + 0.3, cz, 1, 0, 0, 0, 0);
            }
        }
    }

    // ---- Events ----------------------------------------------------------

    /** Called every tick for each online player: passive imbue effects. */
    public static void tick(ServerPlayer player) {
        WeaponCharge.tick(player);
        hunterTick(player);
        if (player.tickCount % 10 != 0) {
            return;
        }
        // Fire: Fire Resistance while holding the weapon (and a few seconds after).
        if (hasImbue(player.getMainHandItem(), "fire")) {
            int ticks = FractureConfig.get("imbue_fire_resist_seconds") * 20;
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, ticks, 0, true, false, false));
        }
    }

    /** Called when a player lands a direct hit with the given weapon. */
    public static void onHit(ServerPlayer attacker, LivingEntity target, ItemStack weapon) {
        if (hasImbue(weapon, "stun")) {
            stun(attacker, target);
        }
        if (hasImbue(weapon, "hunter")) {
            hunt(attacker, target);
        }
        if (hasStatic(weapon)) {
            staticChain(attacker, target);
        }
    }

    private static void stun(ServerPlayer attacker, LivingEntity target) {
        // The weapon must have been held long enough first.
        if (!WeaponCharge.isArmed(attacker)) {
            return;
        }
        int cooldownTicks = FractureConfig.get("imbue_stun_cooldown_seconds") * 20;
        int now = attacker.tickCount;
        Integer last = LAST_STUN.get(attacker.getUUID());
        // "now >= last" guards against the attacker's clock restarting after a respawn.
        if (last != null && now >= last && now - last < cooldownTicks) {
            return;
        }
        LAST_STUN.put(attacker.getUUID(), now);

        int ticks = FractureConfig.get("imbue_stun_ticks");
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 6));
        target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, ticks, 3));

        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    25, 0.4, 0.6, 0.4, 0.15);
        }
        StrainEffects.sound(attacker, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.3f, 2.0f);
        attacker.sendSystemMessage(Component.literal("Stun!"), true);
        if (target instanceof ServerPlayer victim) {
            victim.sendSystemMessage(Component.literal("You are stunned!"), true);
        }
    }
}