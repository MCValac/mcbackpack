package io.github.mcvalac.mcbackpack.bukkit.session;

import io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The backpacks in use on this server, and the contents that are not stored yet.
 *
 * <p>A backpack is reserved from the moment a player asks for it until its contents are
 * stored again. Meanwhile nobody else can open it, so its items never exist twice. Contents
 * that could not be stored stay in memory: the next open shows them, and the next close or
 * the shutdown stores them again.</p>
 */
public final class BackpackSessions {

    private final MCBackpackProvider provider;
    private final Logger logger;

    private final Set<String> reserved = ConcurrentHashMap.newKeySet();
    private final Map<String, Inventory> open = new ConcurrentHashMap<>();
    private final Map<String, ItemStack[]> unsaved = new ConcurrentHashMap<>();

    /**
     * Creates the sessions.
     *
     * @param provider Where backpacks are stored.
     * @param logger   Hears about contents that could not be stored.
     */
    public BackpackSessions(MCBackpackProvider provider, Logger logger) {
        this.provider = provider;
        this.logger = logger;
    }

    /**
     * Reserves a backpack.
     *
     * @param uuid The backpack.
     * @return False when it is in use or its last contents are still being stored.
     */
    boolean reserve(String uuid) {
        return reserved.add(uuid);
    }

    /**
     * Gives up a reservation that opened nothing.
     *
     * @param uuid The backpack.
     */
    void release(String uuid) {
        open.remove(uuid);
        reserved.remove(uuid);
    }

    /**
     * Gets contents that could not be stored, which are newer than the stored ones.
     *
     * @param uuid The backpack.
     * @return The contents, or null when the stored ones are current.
     */
    ItemStack[] unsaved(String uuid) {
        return unsaved.get(uuid);
    }

    /**
     * Records the inventory a reserved backpack is shown in.
     *
     * @param uuid      The backpack.
     * @param inventory The inventory.
     */
    void show(String uuid, Inventory inventory) {
        open.put(uuid, inventory);
    }

    /**
     * Stores the contents of a backpack that was closed, then lets it be opened again.
     *
     * @param uuid      The backpack.
     * @param inventory The inventory it was shown in.
     * @return A future holding whether the contents are stored; it never fails.
     */
    public CompletableFuture<Boolean> close(String uuid, Inventory inventory) {
        if (!open.remove(uuid, inventory)) {
            // Already stored: this inventory no longer stands for the backpack.
            return CompletableFuture.completedFuture(true);
        }
        unsaved.put(uuid, inventory.getContents());
        return store(uuid).thenApply(stored -> {
            if (!stored) {
                logger.severe("The contents of backpack " + uuid + " could not be stored. They are kept in memory "
                        + "until the backpack is closed again or the server stops.");
            }
            reserved.remove(uuid);
            return stored;
        });
    }

    /**
     * Closes every open backpack and stores all contents, before the database closes. What
     * still cannot be stored is written to a file per backpack.
     *
     * @param mayClose Whether the current thread may close the inventory of a viewer.
     * @param folder   Where the files go.
     * @param timeout  How long to wait for the database.
     */
    public void shutdown(Predicate<HumanEntity> mayClose, Path folder, Duration timeout) {
        for (Map.Entry<String, Inventory> view : open.entrySet()) {
            // A server that keeps running must not leave an inventory open that nothing stores.
            List.copyOf(view.getValue().getViewers()).stream().filter(mayClose).forEach(HumanEntity::closeInventory);
            if (open.remove(view.getKey(), view.getValue())) {
                unsaved.put(view.getKey(), view.getValue().getContents());
            }
        }
        try {
            CompletableFuture.allOf(unsaved.keySet().stream().map(this::store).toArray(CompletableFuture[]::new))
                    .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException | ExecutionException e) {
            logger.log(Level.SEVERE, "Not every backpack could be stored in time.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        unsaved.forEach((uuid, items) -> writeFile(folder, uuid, items));
    }

    /** Stores the kept contents of a backpack and forgets them once they are stored. */
    private CompletableFuture<Boolean> store(String uuid) {
        ItemStack[] items = unsaved.get(uuid);
        if (items == null) {
            return CompletableFuture.completedFuture(true);
        }
        try {
            return provider.save(uuid, InventorySerialization.toBase64(items)).handle((stored, error) -> {
                if (error == null) {
                    unsaved.remove(uuid, items);
                }
                return error == null;
            });
        } catch (IOException | RuntimeException e) {
            logger.log(Level.SEVERE, "The contents of backpack " + uuid + " cannot be written.", e);
            return CompletableFuture.completedFuture(false);
        }
    }

    private void writeFile(Path folder, String uuid, ItemStack[] items) {
        // The identifier comes from an item, so nothing but a plain name may reach the path.
        Path file = folder.resolve(uuid.replaceAll("[^A-Za-z0-9-]", "_") + ".txt");
        try {
            Files.createDirectories(folder);
            Files.writeString(file, InventorySerialization.toBase64(items));
            logger.severe("The contents of backpack " + uuid + " are in " + file
                    + ". Put that text in the content column of the backpack to restore them.");
        } catch (IOException | RuntimeException e) {
            logger.log(Level.SEVERE, "The contents of backpack " + uuid + " are lost: " + file
                    + " cannot be written.", e);
        }
    }
}
