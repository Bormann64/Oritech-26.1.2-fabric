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
    public static final long DEFAULT_ENERGY_TRANSMISSION_POLE_CAPACITY = 5_000_000L;
    public static final int DEFAULT_ENERGY_TRANSMISSION_POLE_MIN_RANGE = 50;
    public static final int DEFAULT_ENERGY_TRANSMISSION_POLE_MAX_RANGE = 1_000;
    public static final long DEFAULT_BIG_SOLAR_PANEL_CAPACITY = 250_000L;
    public static final long DEFAULT_BIG_SOLAR_PANEL_MAX_EXTRACTION = 512L;
    public static final long DEFAULT_BIG_SOLAR_PANEL_ENERGY_PER_TICK = 64L;

    private static final Logger LOGGER = LoggerFactory.getLogger("Oritech/Config");
    private static final String FILE_NAME = "oritech.properties";

    private static long energyPipeTransferRate = DEFAULT_ENERGY_PIPE_TRANSFER_RATE;
    private static long superConductorTransferRate = DEFAULT_SUPERCONDUCTOR_TRANSFER_RATE;
    private static long energyTransmissionPoleCapacity = DEFAULT_ENERGY_TRANSMISSION_POLE_CAPACITY;
    private static int energyTransmissionPoleMinRange = DEFAULT_ENERGY_TRANSMISSION_POLE_MIN_RANGE;
    private static int energyTransmissionPoleMaxRange = DEFAULT_ENERGY_TRANSMISSION_POLE_MAX_RANGE;
    private static long bigSolarPanelCapacity = DEFAULT_BIG_SOLAR_PANEL_CAPACITY;
    private static long bigSolarPanelMaxExtraction = DEFAULT_BIG_SOLAR_PANEL_MAX_EXTRACTION;
    private static long bigSolarPanelEnergyPerTick = DEFAULT_BIG_SOLAR_PANEL_ENERGY_PER_TICK;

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
            energyTransmissionPoleCapacity = readNonNegative(values, "energyTransmissionPoleCapacity",
                    DEFAULT_ENERGY_TRANSMISSION_POLE_CAPACITY);
            energyTransmissionPoleMinRange = readNonNegativeInt(values, "energyTransmissionPoleMinRange",
                    DEFAULT_ENERGY_TRANSMISSION_POLE_MIN_RANGE);
            energyTransmissionPoleMaxRange = readNonNegativeInt(values, "energyTransmissionPoleMaxRange",
                    DEFAULT_ENERGY_TRANSMISSION_POLE_MAX_RANGE);
            bigSolarPanelCapacity = readNonNegative(values, "bigSolarPanelCapacity", DEFAULT_BIG_SOLAR_PANEL_CAPACITY);
            bigSolarPanelMaxExtraction = readNonNegative(values, "bigSolarPanelMaxExtraction", DEFAULT_BIG_SOLAR_PANEL_MAX_EXTRACTION);
            bigSolarPanelEnergyPerTick = readNonNegative(values, "bigSolarPanelEnergyPerTick", DEFAULT_BIG_SOLAR_PANEL_ENERGY_PER_TICK);

            values.setProperty("energyPipeTransferRate", Long.toString(energyPipeTransferRate));
            values.setProperty("superConductorTransferRate", Long.toString(superConductorTransferRate));
            values.setProperty("energyTransmissionPoleCapacity", Long.toString(energyTransmissionPoleCapacity));
            values.setProperty("energyTransmissionPoleMinRange", Integer.toString(energyTransmissionPoleMinRange));
            values.setProperty("energyTransmissionPoleMaxRange", Integer.toString(energyTransmissionPoleMaxRange));
            values.setProperty("bigSolarPanelCapacity", Long.toString(bigSolarPanelCapacity));
            values.setProperty("bigSolarPanelMaxExtraction", Long.toString(bigSolarPanelMaxExtraction));
            values.setProperty("bigSolarPanelEnergyPerTick", Long.toString(bigSolarPanelEnergyPerTick));
            try (Writer writer = Files.newBufferedWriter(file)) {
                values.store(writer, "Oritech Fabric common configuration; values are energy units per transfer tick.");
            }
        } catch (IOException exception) {
            energyPipeTransferRate = DEFAULT_ENERGY_PIPE_TRANSFER_RATE;
            superConductorTransferRate = DEFAULT_SUPERCONDUCTOR_TRANSFER_RATE;
            energyTransmissionPoleCapacity = DEFAULT_ENERGY_TRANSMISSION_POLE_CAPACITY;
            energyTransmissionPoleMinRange = DEFAULT_ENERGY_TRANSMISSION_POLE_MIN_RANGE;
            energyTransmissionPoleMaxRange = DEFAULT_ENERGY_TRANSMISSION_POLE_MAX_RANGE;
            bigSolarPanelCapacity = DEFAULT_BIG_SOLAR_PANEL_CAPACITY;
            bigSolarPanelMaxExtraction = DEFAULT_BIG_SOLAR_PANEL_MAX_EXTRACTION;
            bigSolarPanelEnergyPerTick = DEFAULT_BIG_SOLAR_PANEL_ENERGY_PER_TICK;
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

    public static long energyTransmissionPoleCapacity() {
        return energyTransmissionPoleCapacity;
    }

    public static int energyTransmissionPoleMinRange() {
        return energyTransmissionPoleMinRange;
    }

    public static int energyTransmissionPoleMaxRange() {
        return energyTransmissionPoleMaxRange;
    }

    public static long bigSolarPanelCapacity() { return bigSolarPanelCapacity; }
    public static long bigSolarPanelMaxExtraction() { return bigSolarPanelMaxExtraction; }
    public static long bigSolarPanelEnergyPerTick() { return bigSolarPanelEnergyPerTick; }

    private static int readNonNegativeInt(Properties values, String key, int fallback) {
        String raw = values.getProperty(key);
        if (raw == null || raw.isBlank()) return fallback;
        try {
            int parsed = Integer.parseInt(raw.trim());
            if (parsed < 0) {
                LOGGER.warn("Ignoring negative Oritech config value {}={}", key, raw);
                return fallback;
            }
            return parsed;
        } catch (NumberFormatException exception) {
            LOGGER.warn("Ignoring invalid Oritech config value {}={}", key, raw);
            return fallback;
        }
    }
}
