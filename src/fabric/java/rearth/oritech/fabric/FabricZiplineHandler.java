package rearth.oritech.fabric;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side zipline keepalive lease and client-visible riding state. */
public final class FabricZiplineHandler {
    private static final long KEEPALIVE_TIMEOUT_TICKS = 20L;
    private static final Map<UUID, Long> LAST_ZIPLINED_AT = new HashMap<>();

    private FabricZiplineHandler() {
    }

    public static void receiveKeepAlive(ServerPlayer player) {
        boolean wasZiplining = isZiplining(player);
        LAST_ZIPLINED_AT.put(player.getUUID(), player.level().getGameTime());
        if (!wasZiplining) broadcastState(player, true);
    }

    public static void onPlayerTick(ServerPlayer player) {
        UUID playerId = player.getUUID();
        Long lastZiplineTick = LAST_ZIPLINED_AT.get(playerId);
        if (lastZiplineTick == null) return;

        long age = player.level().getGameTime() - lastZiplineTick;
        if (age < 0L || age > KEEPALIVE_TIMEOUT_TICKS) {
            LAST_ZIPLINED_AT.remove(playerId);
            broadcastState(player, false);
            return;
        }

        player.resetFallDistance();
        player.connection.resetFlyingTicks();
    }

    public static boolean isZiplining(ServerPlayer player) {
        Long lastZiplineTick = LAST_ZIPLINED_AT.get(player.getUUID());
        if (lastZiplineTick == null) return false;
        long age = player.level().getGameTime() - lastZiplineTick;
        return age >= 0L && age <= KEEPALIVE_TIMEOUT_TICKS;
    }

    /** Sends a state update only to clients currently tracking the player. */
    private static void broadcastState(ServerPlayer player, boolean active) {
        ZiplineStatePayload payload = new ZiplineStatePayload(player.getId(), active);
        for (ServerPlayer recipient : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(recipient, payload);
        }
    }

    /** Synchronizes the current state when a client begins tracking this player. */
    public static void sendStateTo(ServerPlayer recipient, ServerPlayer trackedPlayer, boolean active) {
        ServerPlayNetworking.send(recipient,
                new ZiplineStatePayload(trackedPlayer.getId(), active));
    }

    /** Disconnect cleanup also clears the state on clients that still track the entity. */
    public static void clear(ServerPlayer player) {
        if (LAST_ZIPLINED_AT.remove(player.getUUID()) != null) {
            broadcastState(player, false);
        }
    }

    /** Test and lifecycle helper for UUID-only cleanup where no player object is available. */
    public static void clear(UUID playerId) {
        LAST_ZIPLINED_AT.remove(playerId);
    }
}
