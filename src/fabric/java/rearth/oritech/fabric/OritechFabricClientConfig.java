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

/** Client-only zipline movement settings, matching the original Oritech client config defaults. */
public final class OritechFabricClientConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("Oritech/ClientConfig");
    private static final String FILE_NAME = "oritech-client.properties";

    private static final float DEFAULT_MAX_SPEED = 8.0F;
    private static final float DEFAULT_ACCELERATION = 0.1F;
    private static final boolean DEFAULT_AUTO_JUMP = true;
    private static final boolean DEFAULT_CAMERA_SWITCH = true;

    private static float maxZiplineSpeed = DEFAULT_MAX_SPEED;
    private static float ziplineAcceleration = DEFAULT_ACCELERATION;
    private static boolean ziplineAutoJump = DEFAULT_AUTO_JUMP;
    private static boolean ziplineCameraSwitch = DEFAULT_CAMERA_SWITCH;

    private OritechFabricClientConfig() {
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

            maxZiplineSpeed = (float) readBoundedDouble(values, "maxZiplineSpeed",
                    DEFAULT_MAX_SPEED, 0.0, 100.0);
            ziplineAcceleration = (float) readBoundedDouble(values, "ziplineAcceleration",
                    DEFAULT_ACCELERATION, 0.0, 10.0);
            ziplineAutoJump = readBoolean(values, "ziplineAutoJump", DEFAULT_AUTO_JUMP);
            ziplineCameraSwitch = readBoolean(values, "ziplineCameraSwitch", DEFAULT_CAMERA_SWITCH);

            values.setProperty("maxZiplineSpeed", Float.toString(maxZiplineSpeed));
            values.setProperty("ziplineAcceleration", Float.toString(ziplineAcceleration));
            values.setProperty("ziplineAutoJump", Boolean.toString(ziplineAutoJump));
            values.setProperty("ziplineCameraSwitch", Boolean.toString(ziplineCameraSwitch));
            try (Writer writer = Files.newBufferedWriter(file)) {
                values.store(writer, "Oritech Fabric client settings. Restart the client after editing.");
            }
        } catch (IOException exception) {
            maxZiplineSpeed = DEFAULT_MAX_SPEED;
            ziplineAcceleration = DEFAULT_ACCELERATION;
            ziplineAutoJump = DEFAULT_AUTO_JUMP;
            ziplineCameraSwitch = DEFAULT_CAMERA_SWITCH;
            LOGGER.error("Could not load or write Oritech client configuration at {}", file, exception);
        }
    }

    private static double readBoundedDouble(
            Properties values, String key, double fallback, double minimum, double maximum) {
        String raw = values.getProperty(key);
        if (raw == null || raw.isBlank()) return fallback;
        try {
            double parsed = Double.parseDouble(raw.trim());
            if (!Double.isFinite(parsed)) {
                LOGGER.warn("Ignoring non-finite Oritech client config value {}={}", key, raw);
                return fallback;
            }
            double clamped = Math.max(minimum, Math.min(maximum, parsed));
            if (clamped != parsed) {
                LOGGER.warn("Clamped Oritech client config value {}={} to {}", key, raw, clamped);
            }
            return clamped;
        } catch (NumberFormatException exception) {
            LOGGER.warn("Ignoring invalid Oritech client config value {}={}", key, raw);
            return fallback;
        }
    }

    private static boolean readBoolean(Properties values, String key, boolean fallback) {
        String raw = values.getProperty(key);
        if (raw == null || raw.isBlank()) return fallback;
        if ("true".equalsIgnoreCase(raw.trim())) return true;
        if ("false".equalsIgnoreCase(raw.trim())) return false;
        LOGGER.warn("Ignoring invalid Oritech client config value {}={}", key, raw);
        return fallback;
    }

    public static float maxZiplineSpeed() {
        return maxZiplineSpeed;
    }

    public static float ziplineAcceleration() {
        return ziplineAcceleration;
    }

    public static boolean ziplineAutoJump() {
        return ziplineAutoJump;
    }

    public static boolean ziplineCameraSwitch() {
        return ziplineCameraSwitch;
    }
}
