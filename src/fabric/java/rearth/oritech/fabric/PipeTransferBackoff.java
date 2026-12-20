package rearth.oritech.fabric;

/**
 * Transient per-interface scheduling state matching Oritech's original idle retry policy.
 */
public final class PipeTransferBackoff {
    private final int idleThreshold;
    private final int maxInterval;
    private final int tickOffset;

    private long idleSinceTick = -1;
    private long nextAttemptTick;
    private int retryInterval;

    public PipeTransferBackoff(int idleThreshold, int maxInterval, int tickOffset) {
        this.idleThreshold = idleThreshold;
        this.maxInterval = maxInterval;
        this.tickOffset = tickOffset;
    }

    public boolean shouldAttempt(long gameTime, int normalInterval) {
        if (retryInterval > 0) return gameTime >= nextAttemptTick;
        return Math.floorMod(gameTime, normalInterval) == Math.floorMod(tickOffset, normalInterval);
    }

    public void recordAttempt(long gameTime, int normalInterval, boolean transferred) {
        if (transferred) {
            reset();
            idleSinceTick = gameTime;
            return;
        }

        if (idleSinceTick < 0) idleSinceTick = gameTime;
        if (gameTime - idleSinceTick < idleThreshold) return;

        retryInterval = Math.clamp(
                2L * Math.max(normalInterval, retryInterval),
                normalInterval,
                Math.max(normalInterval, maxInterval));
        nextAttemptTick = gameTime + retryInterval;
    }

    public void reset() {
        idleSinceTick = -1;
        nextAttemptTick = 0;
        retryInterval = 0;
    }
}
