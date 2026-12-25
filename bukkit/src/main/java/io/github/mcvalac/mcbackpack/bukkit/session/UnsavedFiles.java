package io.github.mcvalac.mcbackpack.bukkit.session;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Keeps contents that could not be stored in one file per backpack, so they survive a stop or a crash of
 * the server. A file holds three lines: the backpack, the lock holder and the contents.
 */
public final class UnsavedFiles {

    private static final String SUFFIX = ".txt";
    private static final String REPLACED_SUFFIX = ".replaced";

    private final Path folder;
    private final Logger logger;

    /**
     * Creates the files.
     *
     * @param folder Where they are.
     * @param logger Hears about files that cannot be used.
     */
    public UnsavedFiles(Path folder, Logger logger) {
        this.folder = folder;
        this.logger = logger;
    }

    /**
     * Writes or replaces the file of a backpack.
     *
     * @param unsaved The contents.
     */
    void write(UnsavedContents unsaved) {
        Path file = file(unsaved.uuid());
        try {
            Files.createDirectories(folder);
            // Written beside the file first: a crash must not leave half a backpack.
            Path draft = Files.writeString(file.resolveSibling(file.getFileName() + ".tmp"),
                    String.join("\n", unsaved.uuid(), unsaved.holder(), unsaved.contents()));
            Files.move(draft, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            logger.log(Level.SEVERE, "The contents of backpack " + unsaved.uuid() + " are only in memory: " + file
                    + " cannot be written.", e);
        }
    }

    /**
     * Deletes the file of a backpack whose contents are stored.
     *
     * @param uuid The backpack.
     */
    void delete(String uuid) {
        try {
            Files.deleteIfExists(file(uuid));
        } catch (IOException e) {
            logger.log(Level.WARNING, "The file of backpack " + uuid + " cannot be deleted.", e);
        }
    }

    /**
     * Puts contents aside that another server's contents replaced. An administrator has to look at them.
     *
     * @param unsaved The contents.
     */
    void putAside(UnsavedContents unsaved) {
        write(unsaved);
        Path file = file(unsaved.uuid());
        Path aside = file.resolveSibling(file.getFileName() + "." + System.currentTimeMillis() + REPLACED_SUFFIX);
        try {
            Files.move(file, aside);
            logger.severe("Another server opened backpack " + unsaved.uuid() + " before its contents were stored. "
                    + "What this server had is in " + aside + ".");
        } catch (IOException e) {
            logger.log(Level.SEVERE, "The replaced contents of backpack " + unsaved.uuid() + " cannot be kept.", e);
        }
    }

    /** {@return the contents an earlier run of the server left} */
    List<UnsavedContents> readAll() {
        List<UnsavedContents> found = new ArrayList<>();
        if (!Files.isDirectory(folder)) {
            return found;
        }
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(SUFFIX)).toList()) {
                String[] lines = Files.readString(file).split("\n", 3);
                if (lines.length == 3) {
                    found.add(new UnsavedContents(lines[0], lines[1], lines[2]));
                } else {
                    logger.severe(file + " is no file of unsaved backpack contents.");
                }
            }
        } catch (IOException e) {
            logger.log(Level.SEVERE, "The unsaved backpacks in " + folder + " cannot be read.", e);
        }
        return found;
    }

    /** The identifier comes from an item, so nothing but a plain name may reach the path. */
    private Path file(String uuid) {
        return folder.resolve(uuid.replaceAll("[^A-Za-z0-9-]", "_") + SUFFIX);
    }
}
