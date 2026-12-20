package rearth.oritech.fabric;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Common configuration for the values used by the Oritech energy logistics network. */
public final class OritechFabricConfig {
    public static final long DEFAULT_ENERGY_PIPE_TRANSFER_RATE = 25_000L;
    public static final long DEFAULT_SUPERCONDUCTOR_TRANSFER_RATE = 4_194_304L;

    private static final Logger LOGGER = LoggerFactory.getLogger("Oritech/Config");
    private static final String FILE_NAME = "oritech.properties";

    private static long energyPipeTransferRate = DEFAULT_ENERGY_PIPE_TRANSFER_RATE;
    private static long superConductorTransferRate = DEFAULT_SUPERCONDUCTOR_TRANSFER_RATE;

    private OritechFabricConfig() {
    }

    public static synchronized void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        Properties values = new Properties();
        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                try (Reader reader = Files.newBufferedReader(file)) {
                    values.load(reader);
                }
            }
            energyPipeTransferRate = readNonNegative(values, "energyPipeTransferRate",
                    DEFAULT_ENERGY_PIPE_TRANSFER_RATE);
            superConductorTransferRate = readNonNegative(values, "superConductorTransferRate",
                    DEFAULT_SUPERCONDUCTOR_TRANSFER_RATE);

            values.setProperty("energyPipeTransferRate", Long.toString(energyPipeTransferRate));
            values.setProperty("superConductorTransferRate", Long.toString(superConductorTransferRate));
            try (Writer writer = Files.newBufferedWriter(file)) {
                values.store(writer, "Oritech Fabric common configuration; values are energy units per transfer tick.");
            }
        } catch (IOException exception) {
            energyPipeTransferRate = DEFAULT_ENERGY_PIPE_TRANSFER_RATE;
            superConductorTransferRate = DEFAULT_SUPERCONDUCTOR_TRANSFER_RATE;
            LOGGER.error("Could not load or write Oritech configuration at {}", file, exception);
        }
    }

    private static long readNonNegative(Properties values, String key, long fallback) {
        String raw = values.getProperty(key);
        if (raw == null || raw.isBlank()) return fallback;
        try {
            long parsed = Long.parseLong(raw.trim());
            if (parsed < 0L) {
                LOGGER.warn("Ignoring negative Oritech config value {}={}", key, raw);
                return fallback;
            }
            return parsed;
        } catch (NumberFormatException exception) {
            LOGGER.warn("Ignoring invalid Oritech config value {}={}", key, raw);
            return fallback;
        }
    }

    public static long energyPipeTransferRate() {
        return energyPipeTransferRate;
    }

    public static long superConductorTransferRate() {
        return superConductorTransferRate;
    }
}
