package io.github.mcvalac.mcbackpack.api.db;

/**
 * The backpack is in use: another holder has its lock, so its contents may not be read for a change or written.
 */
public final class BackpackLockedException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param uuid The backpack.
     */
    public BackpackLockedException(String uuid) {
        super("Backpack " + uuid + " is in use");
    }
}
