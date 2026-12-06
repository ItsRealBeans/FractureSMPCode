package com.fracturesmp.strain;

import com.fracturesmp.FractureSMP;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;

public final class StrainManager {
    private static final Map<UUID, StrainState> STATES = new ConcurrentHashMap<>();

    private StrainManager() {
    }

    public static StrainState get(UUID playerId) {
        return STATES.computeIfAbsent(playerId, id -> new StrainState());
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("fracturesmp-strain.properties");
    }

    /** Writes every player who currently has Strain to disk. */
    public static void save() {
        Properties props = new Properties();
        for (Map.Entry<UUID, StrainState> entry : STATES.entrySet()) {
            int strain = entry.getValue().getStrain();
            if (strain > 0) {
                props.setProperty(entry.getKey().toString(), Integer.toString(strain));
            }
        }
        try (Writer writer = Files.newBufferedWriter(file())) {
            props.store(writer, "FractureSMP saved Strain");
        } catch (IOException e) {
            FractureSMP.LOGGER.warn("Could not save Strain", e);
        }
    }

    /** Reads saved Strain from disk (called once when the mod starts). */
    public static void load() {
        Path path = file();
        if (!Files.exists(path)) {
            return;
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            props.load(reader);
        } catch (IOException e) {
            FractureSMP.LOGGER.warn("Could not read saved Strain", e);
            return;
        }
        for (String key : props.stringPropertyNames()) {
            try {
                UUID id = UUID.fromString(key);
                int strain = Integer.parseInt(props.getProperty(key).trim());
                get(id).setStrain(strain);
            } catch (IllegalArgumentException ignored) {
                // skip any line that isn't a valid player id and number
            }
        }
    }
}