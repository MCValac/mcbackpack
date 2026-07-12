package io.github.mcvalac.mcbackpack.bukkit.scheduler;

import org.bukkit.entity.Entity;

/**
 * Static access point to the active {@link PlatformScheduler}.
 * <p>
 * Each platform plugin installs its scheduler during {@code onEnable} via
 * {@link #set(PlatformScheduler)}; shared bukkit code then schedules work
 * through the convenience methods here without knowing the platform.
 * </p>
 */
public final class Schedulers {

    private static PlatformScheduler scheduler;

    private Schedulers() {
    }

    /**
     * Installs the platform scheduler implementation. Call once during plugin enable.
     *
     * @param impl the platform-specific scheduler
     */
    public static void set(PlatformScheduler impl) {
        scheduler = impl;
    }

    /**
     * @return the active platform scheduler, or {@code null} if none was installed
     */
    public static PlatformScheduler get() {
        return scheduler;
    }

    /**
     * Runs a task on the thread that owns the given entity (no retired callback).
     *
     * @param entity the entity whose owning thread should execute the task
     * @param task   the task to run
     */
    public static void runForEntity(Entity entity, Runnable task) {
        scheduler.runForEntity(entity, task, null);
    }

    /**
     * Runs a task on the thread that owns the given entity.
     *
     * @param entity  the entity whose owning thread should execute the task
     * @param task    the task to run
     * @param retired callback invoked if the entity is no longer valid; may be {@code null}
     */
    public static void runForEntity(Entity entity, Runnable task, Runnable retired) {
        scheduler.runForEntity(entity, task, retired);
    }

    /**
     * Runs a task asynchronously, off the main server thread.
     *
     * @param task the task to run
     */
    public static void runAsync(Runnable task) {
        scheduler.runAsync(task);
    }

    /**
     * Schedules a repeating asynchronous task.
     *
     * @param task               the task to run on each interval
     * @param initialDelayMillis delay before the first execution, in milliseconds
     * @param periodMillis       interval between executions, in milliseconds
     * @return a handle that can cancel the repeating task
     */
    public static PlatformTask runAsyncAtFixedRate(Runnable task, long initialDelayMillis, long periodMillis) {
        return scheduler.runAsyncAtFixedRate(task, initialDelayMillis, periodMillis);
    }
}
