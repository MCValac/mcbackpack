package io.github.mcvalac.mcbackpack.bukkit.manager;

import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformTask;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;

import java.util.logging.Logger;

/**
 * Probes a remote backend every 10 seconds, so backpacks stay closed while the central
 * server is starting or down and open again once it answers.
 */
public class CentralServerMonitor {

    private static final long RETRY_INTERVAL_MILLIS = 10_000L;

    private final IMCBackpackDB database;
    private final Logger logger;
    private final PlatformTask task;

    /** The last answer; null until the first probe ends. */
    private volatile Boolean available;

    /**
     * Starts probing.
     *
     * @param database  The remote backend.
     * @param scheduler The server's scheduler.
     * @param logger    Hears when the server goes away or comes back.
     */
    public CentralServerMonitor(IMCBackpackDB database, PlatformScheduler scheduler, Logger logger) {
        this.database = database;
        this.logger = logger;
        logger.info("Central server monitor started. Backpacks stay locked until the server responds. "
                + "Retrying every " + RETRY_INTERVAL_MILLIS / 1000L + " seconds.");
        this.task = scheduler.runAsyncTimer(() -> this.database.healthCheck().thenAccept(this::record),
                0L, RETRY_INTERVAL_MILLIS);
    }

    /** Keeps a result, and logs it only when it changed. */
    private synchronized void record(boolean healthy) {
        if (available != null && available == healthy) {
            return;
        }
        available = healthy;
        if (healthy) {
            logger.info("Central server is reachable. Players can open backpacks.");
        } else {
            logger.warning("Central server is unreachable. Players cannot open backpacks; retrying every "
                    + RETRY_INTERVAL_MILLIS / 1000L + " seconds...");
        }
    }

    /** {@return whether the last probe reached the server} */
    public boolean isAvailable() {
        return Boolean.TRUE.equals(available);
    }

    /** Stops probing. */
    public void stop() {
        task.cancel();
    }
}
