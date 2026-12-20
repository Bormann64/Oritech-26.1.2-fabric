package rearth.oritech.fabric;

import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side lease that protects actively ziplining players from fall damage and anti-flying kicks. */
public final class FabricZiplineHandler {
    private static final long KEEPALIVE_TIMEOUT_TICKS = 20L;
    private static final Map<UUID, Long> LAST_ZIPLINED_AT = new HashMap<>();

    private FabricZiplineHandler() {
    }

    public static void receiveKeepAlive(ServerPlayer player) {
        LAST_ZIPLINED_AT.put(player.getUUID(), player.level().getGameTime());
    }

    public static void onPlayerTick(ServerPlayer player) {
        UUID playerId = player.getUUID();
        Long lastZiplineTick = LAST_ZIPLINED_AT.get(playerId);
        if (lastZiplineTick == null) return;

        long age = player.level().getGameTime() - lastZiplineTick;
        if (age < 0L || age > KEEPALIVE_TIMEOUT_TICKS) {
            LAST_ZIPLINED_AT.remove(playerId);
            return;
        }

        player.resetFallDistance();
        player.connection.aboveGroundTickCount = 0;
    }

    public static void clear(UUID playerId) {
        LAST_ZIPLINED_AT.remove(playerId);
    }
}
