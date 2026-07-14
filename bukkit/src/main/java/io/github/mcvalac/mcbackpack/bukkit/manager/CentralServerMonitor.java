package io.github.mcvalac.mcbackpack.bukkit.manager;

import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.PlatformTask;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.Schedulers;

import java.util.logging.Logger;

/**
 * Tracks reachability of a remote backpack backend — in practice the central REST server,
 * which can be cold-booting or briefly offline.
 * <p>
 * Once {@link #start() started}, the monitor probes {@link IMCBackpackDB#healthCheck()}
 * immediately and then every {@value #RETRY_INTERVAL_MILLIS} milliseconds. The latest result
 * is exposed through {@link #isAvailable()} so gameplay code (for example the backpack open
 * listener) can refuse to open a backpack while the server is unreachable and resume
 * automatically once it recovers.
 * </p>
 * <p>
 * Probing is asynchronous and off the main server thread; {@link #isAvailable()} reads a
 * {@code volatile} flag and is safe to call from any thread.
 * </p>
 */
public class CentralServerMonitor {

    /** Fixed retry cadence: the central server is re-probed every 10 seconds. */
    private static final long RETRY_INTERVAL_MILLIS = 10_000L;

    private final IMCBackpackDB database;
    private final Logger logger;

    /** Latest probe result; {@code volatile} for cross-thread reads via {@link #isAvailable()}. */
    private volatile boolean available = false;

    /** Whether at least one probe has completed; guarded by {@code this} in {@link #updateState}. */
    private boolean initialized = false;

    /** Handle to the repeating probe task, or {@code null} while stopped. */
    private PlatformTask task;

    /**
     * @param database the backend to probe (expected to be a remote backend).
     * @param logger   the plugin logger used to report reachability transitions.
     */
    public CentralServerMonitor(IMCBackpackDB database, Logger logger) {
        this.database = database;
        this.logger = logger;
    }

    /**
     * Starts periodic health probing. The first probe runs almost immediately, then repeats
     * every 10 seconds. Calling this more than once has no additional effect.
     */
    public synchronized void start() {
        if (task != null) {
            return;
        }
        logger.info("Central server monitor started. Backpacks stay locked until the server responds. "
                + "Retrying every " + (RETRY_INTERVAL_MILLIS / 1000L) + " seconds.");
        task = Schedulers.runAsyncAtFixedRate(this::probe, 0L, RETRY_INTERVAL_MILLIS);
    }

    /**
     * Fires a single asynchronous health probe and records its outcome. Any failure of the
     * probe itself is treated as "unreachable".
     */
    private void probe() {
        database.healthCheck()
                .thenAccept(this::updateState)
                .exceptionally(ex -> {
                    updateState(false);
                    return null;
                });
    }

    /**
     * Records a probe result, logging only on reachability transitions (and on the first
     * result) so a prolonged outage does not spam the console.
     *
     * @param healthy whether the latest probe reached the server.
     */
    private synchronized void updateState(boolean healthy) {
        boolean previous = available;
        boolean firstResult = !initialized;
        available = healthy;
        initialized = true;

        if (healthy && (firstResult || !previous)) {
            logger.info("Central server is reachable. Players can open backpacks.");
        } else if (!healthy && (firstResult || previous)) {
            logger.warning("Central server is unreachable. Players cannot open backpacks; retrying every "
                    + (RETRY_INTERVAL_MILLIS / 1000L) + " seconds...");
        }
    }

    /**
     * @return {@code true} if the most recent probe found the central server reachable.
     *         Returns {@code false} until the first successful probe completes.
     */
    public boolean isAvailable() {
        return available;
    }

    /**
     * Stops health probing and marks the server unavailable. Safe to call multiple times.
     */
    public synchronized void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        available = false;
        initialized = false;
    }
}
