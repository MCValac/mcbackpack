package io.github.mcvalac.mcbackpack.bukkit.session;

import io.github.mcengine.mclibs.common.settings.LocalStore;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Keeps contents that could not be stored in the local database of MCLibs, one text per backpack, so they
 * survive a stop or a crash of the server. A text holds three lines: the backpack, the lock holder and the
 * contents.
 */
public final class UnsavedBackpacks {

    private static final String KEPT = "backpack-";
    private static final String REPLACED = "replaced-";

    private final LocalStore local;
    private final Logger logger;

    /**
     * Creates the store.
     *
     * @param local  What this plugin keeps on this server.
     * @param logger Hears about texts that cannot be used.
     */
    public UnsavedBackpacks(LocalStore local, Logger logger) {
        this.local = local;
        this.logger = logger;
    }

    /**
     * Writes or replaces the contents of a backpack.
     *
     * @param unsaved The contents.
     */
    void write(UnsavedContents unsaved) {
        try {
            local.write(key(KEPT, unsaved.uuid()), text(unsaved));
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "The contents of backpack " + unsaved.uuid() + " are only in memory: "
                    + "the local database of MCLibs does not take them.", e);
        }
    }

    /**
     * Deletes the contents of a backpack that are stored now.
     *
     * @param uuid The backpack.
     */
    void delete(String uuid) {
        try {
            local.delete(key(KEPT, uuid));
        } catch (RuntimeException e) {
            logger.log(Level.WARNING, "The kept contents of backpack " + uuid + " cannot be deleted.", e);
        }
    }

    /**
     * Puts contents aside that another server's contents replaced. An administrator has to look at them.
     *
     * @param unsaved The contents.
     */
    void putAside(UnsavedContents unsaved) {
        String aside = key(REPLACED, unsaved.uuid()) + "-" + System.currentTimeMillis();
        try {
            local.write(aside, text(unsaved));
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "The replaced contents of backpack " + unsaved.uuid() + " cannot be kept.", e);
            return;
        }
        logger.severe("Another server opened backpack " + unsaved.uuid() + " before its contents were stored. "
                + "What this server had is in the local database of MCLibs, as " + aside + ".");
        // Only now: the contents must exist at every moment.
        delete(unsaved.uuid());
    }

    /** {@return the contents an earlier run of the server left} */
    List<UnsavedContents> readAll() {
        List<UnsavedContents> found = new ArrayList<>();
        try {
            local.read().forEach((key, text) -> {
                if (!key.startsWith(KEPT)) {
                    return;
                }
                String[] lines = text.split("\n", 3);
                if (lines.length == 3) {
                    found.add(new UnsavedContents(lines[0], lines[1], lines[2]));
                } else {
                    logger.severe(key + " in the local database of MCLibs holds no backpack contents.");
                }
            });
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "The unsaved backpacks in the local database of MCLibs cannot be read.", e);
        }
        return found;
    }

    private static String text(UnsavedContents unsaved) {
        return String.join("\n", unsaved.uuid(), unsaved.holder(), unsaved.contents());
    }

    /** The identifier comes from an item, and a dot would put one key below another. */
    private static String key(String kind, String uuid) {
        return kind + uuid.replaceAll("[^A-Za-z0-9-]", "_");
    }
}
