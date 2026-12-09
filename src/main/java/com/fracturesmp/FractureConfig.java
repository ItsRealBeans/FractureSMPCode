package com.fracturesmp;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class FractureConfig {

    public static final class Setting {
        public final String key;
        public final int defaultValue;
        public final int min;
        public final int max;
        public final String description;
        private int value;

        Setting(String key, int defaultValue, int min, int max, String description) {
            this.key = key;
            this.defaultValue = defaultValue;
            this.min = min;
            this.max = max;
            this.description = description;
            this.value = defaultValue;
        }

        public int get() {
            return value;
        }
    }

    private static final Map<String, Setting> SETTINGS = new LinkedHashMap<>();

    static {
        add("strain_per_hp", 2, 1, 20, "Strain gained per half-heart of damage taken");
        add("recovery_delay_seconds", 10, 0, 600, "Seconds without damage before Strain starts falling");
        add("recovery_per_second", 1, 1, 50, "Strain lost per second while recovering");
        add("full_reset_seconds", 60, 1, 3600, "Seconds without damage before Strain resets to 0");
        add("pvp_only", 1, 0, 1, "1 = only damage from other players adds Strain");
        add("healing_penalty", 1, 0, 1, "1 = healing reduction is active");
        add("healing_cut_cracked", 10, 0, 100, "Percent less healing at Cracked");
        add("healing_cut_broken", 20, 0, 100, "Percent less healing at Broken");
        add("healing_cut_shatter", 35, 0, 100, "Percent less healing at Shatter");
        add("healing_cut_fracture", 50, 0, 100, "Percent less healing at Fracture");
        add("extra_damage", 1, 0, 1, "1 = extra damage taken is active");
        add("extra_damage_broken", 7, 0, 300, "Percent more damage taken at Broken");
        add("extra_damage_shatter", 15, 0, 300, "Percent more damage taken at Shatter");
        add("extra_damage_fracture", 25, 0, 300, "Percent more damage taken at Fracture");
        add("relief_amount", 25, 1, 100, "Strain removed by one Fractured Gem");
        add("weapon_wear", 1, 0, 1, "1 = weapons gain wear from hitting players");
        add("weapon_max_wear", 300, 1, 100000, "Hits a weapon survives before it Fractures");
        add("weapon_wear_per_hit", 1, 1, 1000, "Wear added per hit on a player");
        add("weapon_fracture_damage_cut", 50, 0, 100, "Percent less damage a Fractured weapon deals");
        add("forge_repair_levels", 3, 1, 39, "XP levels the Forge charges to repair a Fractured weapon");
        add("forge_imbue_levels", 5, 1, 39, "XP levels the Forge charges to imbue a Fractured weapon");
        add("imbue_fire_resist_seconds", 4, 1, 60, "Seconds Fire Resistance lasts after holding a Fire weapon");
        add("imbue_stun_ticks", 20, 1, 200, "Stun length in ticks (20 = 1 second)");
        add("imbue_stun_cooldown_seconds", 8, 0, 300, "Seconds between Stun triggers per player");
        add("imbue_smash_fall_blocks", 6, 1, 100, "Fall height a Smash mace counts as having fallen");
        add("imbue_smash_cooldown_seconds", 10, 0, 600, "Seconds between Smash triggers per player");
        add("imbue_hunter_bonus_percent", 5, 0, 200, "Percent more damage the Hunter deals to their prey");
        add("imbue_hunter_expire_seconds", 60, 1, 3600, "Seconds without hitting prey before the mark fades");
        add("imbue_spear_surge_percent", 50, 0, 500, "Percent of extra launch a Surge spear adds to Lunge");
        add("imbue_spear_surge_cooldown_seconds", 30, 0, 600, "Seconds between Surge triggers per player");
        add("imbue_spear_surge_free_seconds", 3, 1, 30, "Seconds of slowdown-free movement after a Surge");
        add("imbue_static_range", 6, 1, 32, "Blocks a Static chain can jump from one target to the next");
        add("imbue_static_jumps", 6, 1, 50, "Most jumps in one Static chain");
        add("imbue_static_hits_per_target", 2, 1, 10, "Most times one Static chain can hit the same target");
        add("imbue_static_damage", 5, 0, 200, "Damage per Static jump, in health points (2 = 1 heart)");
        add("imbue_static_cooldown_ticks", 130, 0, 12000, "Ticks between Static triggers per player (20 = 1 second)");
        add("imbue_overload_max_levels", 20, 1, 100, "Most times a crossbow can be Overloaded");
        add("imbue_overload_level_ticks", 50, 1, 1200, "Extra charge ticks per Overload level (20 = 1 second)");
        add("imbue_overload_damage_percent", 10, 0, 200, "Percent more arrow damage per Overload level (added together, not compounding)");
        add("imbue_overload_accurate_level", 5, 1, 100, "Overload level where arrow spread reaches zero");
        add("imbue_overload_straight_level", 10, 1, 100, "Overload level where arrows stop dropping and fly straight");
        add("imbue_tremor_health", 20, 1, 1000, "Damage needed to destroy a Tremor catalyst");
        add("imbue_tremor_radius", 8, 1, 64, "Blocks around a catalyst that feel the tremors");
        add("imbue_tremor_interval_ticks", 40, 5, 1200, "Ticks between tremors (20 = 1 second)");
        add("imbue_tremor_slow_ticks", 60, 1, 600, "Ticks a tremor slows players for");
        add("imbue_tremor_slow_level", 2, 1, 10, "Slowness level from a tremor");
        add("imbue_tremor_swap_percent", 25, 0, 100, "Percent chance per tremor that a player's hotbar swaps (once per catalyst per player)");
        add("imbue_tremor_lifetime_seconds", 60, 5, 3600, "Seconds before a catalyst fades away by itself");
        add("imbue_tremor_hit_cooldown_ticks", 10, 0, 200, "Ticks after a hit before a Tremor catalyst can be damaged again (20 = 1 second)");
    }

    private FractureConfig() {
    }

    private static void add(String key, int def, int min, int max, String description) {
        SETTINGS.put(key, new Setting(key, def, min, max, description));
    }

    public static int get(String key) {
        Setting s = SETTINGS.get(key);
        return s == null ? 0 : s.value;
    }

    public static Setting getSetting(String key) {
        return SETTINGS.get(key);
    }

    public static Collection<Setting> all() {
        return SETTINGS.values();
    }

    public static void set(String key, int value) {
        Setting s = SETTINGS.get(key);
        if (s == null) {
            return;
        }
        s.value = clamp(s, value);
        save();
    }

    public static void resetAll() {
        for (Setting s : SETTINGS.values()) {
            s.value = s.defaultValue;
        }
        save();
    }

    private static int clamp(Setting s, int value) {
        return Math.max(s.min, Math.min(s.max, value));
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("fracturesmp.properties");
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) {
            save();
            return;
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            props.load(reader);
        } catch (IOException e) {
            FractureSMP.LOGGER.warn("Could not read FractureSMP settings", e);
            return;
        }
        for (Setting s : SETTINGS.values()) {
            String raw = props.getProperty(s.key);
            if (raw != null) {
                try {
                    s.value = clamp(s, Integer.parseInt(raw.trim()));
                } catch (NumberFormatException ignored) {
                    // keep the default if the text isn't a whole number
                }
            }
        }
    }

    public static void save() {
        Properties props = new Properties();
        for (Setting s : SETTINGS.values()) {
            props.setProperty(s.key, Integer.toString(s.value));
        }
        try (Writer writer = Files.newBufferedWriter(file())) {
            props.store(writer, "FractureSMP settings");
        } catch (IOException e) {
            FractureSMP.LOGGER.warn("Could not save FractureSMP settings", e);
        }
    }
}