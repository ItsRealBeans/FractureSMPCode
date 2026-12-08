package com.fracturesmp.weapon;

import com.fracturesmp.FractureConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;

/** The Overload ancient imbue: hold a crossbow longer to overcharge it. */
public final class Overload {

    private static final String LEVEL_KEY = "fracture_overcharge";
    // A normal crossbow finishes drawing after this many ticks.
    private static final int BASE_TICKS = 25;
    private static final int ORANGE = 0xFF8A1F;

    private static final class Hold {
        ItemStack stack = ItemStack.EMPTY;
        int ticks = 0;
        int lastLevel = 0;
    }

    private static final Map<UUID, Hold> HOLDS = new ConcurrentHashMap<>();

    private Overload() {
    }

    /** True for a working crossbow carrying the Overload imbue. */
    public static boolean isOverloaded(ItemStack stack) {
        return stack != null
                && !stack.isEmpty()
                && stack.getItem() == Items.CROSSBOW
                && !WeaponWear.isFractured(stack)
                && "overload".equals(WeaponWear.getImbue(stack));
    }

    public static int getLevel(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getIntOr(LEVEL_KEY, 0);
    }

    private static void setLevel(ItemStack stack, int level) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(LEVEL_KEY, level));
    }

    private static int levelFor(int heldTicks) {
        if (heldTicks < BASE_TICKS) {
            return 0;
        }
        int per = Math.max(1, FractureConfig.get("imbue_overload_level_ticks"));
        return Math.min(FractureConfig.get("imbue_overload_max_levels"), (heldTicks - BASE_TICKS) / per);
    }

    /** Percent extra damage an arrow from this crossbow deals (0 if not Overloaded). */
    public static int damagePercent(ItemStack weapon) {
        if (!isOverloaded(weapon)) {
            return 0;
        }
        return getLevel(weapon) * FractureConfig.get("imbue_overload_damage_percent");
    }

    /** Runs every tick for every player. */
    public static void tick(ServerPlayer player) {
        UUID id = player.getUUID();
        ItemStack use = player.isUsingItem() ? player.getUseItem() : ItemStack.EMPTY;

        if (isOverloaded(use)) {
            Hold hold = HOLDS.computeIfAbsent(id, k -> new Hold());
            hold.stack = use;
            hold.ticks = player.getTicksUsingItem();
            int level = levelFor(hold.ticks);
            int max = FractureConfig.get("imbue_overload_max_levels");

            if (hold.ticks >= BASE_TICKS) {
                if (level > hold.lastLevel && player.level() instanceof ServerLevel serverLevel) {
                    float pitch = 0.8f + 1.2f * level / Math.max(1, max);
                    serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, pitch);
                }
                hold.lastLevel = level;
                player.sendSystemMessage(
                        Component.literal("Overload x" + level + " / " + max)
                                .withStyle(Style.EMPTY.withColor(ORANGE)),
                        true);
                sparks(player, level);
            }
            return;
        }

        Hold hold = HOLDS.remove(id);
        if (hold != null) {
            int level = levelFor(hold.ticks);
            if (getLevel(hold.stack) != level) {
                setLevel(hold.stack, level);
            }
        }
    }

    private static void sparks(ServerPlayer player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 look = player.getLookAngle();
        double x = player.getX() + look.x * 0.7;
        double y = player.getEyeY() - 0.25 + look.y * 0.7;
        double z = player.getZ() + look.z * 0.7;
        serverLevel.sendParticles(new DustParticleOptions(ORANGE, 0.8f),
                x, y, z, 1 + level / 4, 0.1, 0.1, 0.1, 0.0);
    }

    /** Runs when any entity loads into the world: tightens and straightens Overloaded arrows. */
    public static void onArrowLoad(Entity entity, ServerLevel level) {
        if (!(entity instanceof AbstractArrow arrow) || arrow.tickCount > 0) {
            return;
        }
        if (!(arrow.getOwner() instanceof ServerPlayer owner)) {
            return;
        }
        ItemStack weapon = arrow.getWeaponItem();
        if (!isOverloaded(weapon)) {
            return;
        }
        int level_ = getLevel(weapon);
        if (level_ <= 0) {
            return;
        }

        Vec3 velocity = arrow.getDeltaMovement();
        double speed = velocity.length();
        if (speed > 1.0E-6) {
            Vec3 dir = velocity.scale(1.0 / speed);
            Vec3 look = owner.getLookAngle();
            // Only fix normal spread. Multishot side arrows are far off-line, so leave those.
            if (dir.dot(look) > 0.9962) {
                int accurate = Math.max(1, FractureConfig.get("imbue_overload_accurate_level"));
                double t = Math.min(1.0, level_ / (double) accurate);
                Vec3 aim = dir.scale(1.0 - t).add(look.scale(t)).normalize();
                arrow.setDeltaMovement(aim.scale(speed));
            }
        }
        if (level_ >= FractureConfig.get("imbue_overload_straight_level")) {
            arrow.setNoGravity(true);
        }
    }
}