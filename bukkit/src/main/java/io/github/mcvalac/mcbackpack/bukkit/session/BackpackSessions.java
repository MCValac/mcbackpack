package io.github.mcvalac.mcbackpack.bukkit.session;

import io.github.mcengine.mclibs.bukkit.item.StoredItems;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.item.ItemEdits;
import org.bukkit.ChatColor;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The backpacks in use on this server.
 *
 * <p>A backpack is reserved here and locked in the storage from the moment a player asks for it until its
 * contents are stored again. Meanwhile nobody else can open it, on any server, so its items never exist
 * twice. Contents that could not be stored keep the reservation and the lock, and {@link #refresh} tries
 * them again.</p>
 */
public final class BackpackSessions {

    /** Names this run of the server. A copied server folder or an earlier run never has the same name. */
    private final String holder = UUID.randomUUID().toString();

    private final IMCBackpackDB database;
    private final PlatformScheduler scheduler;
    private final UnsavedBackpacks backup;
    private final Logger logger;
    private final ContentsLimit<ItemStack> limit = new ContentsLimit<>(StoredItems::encode,
            item -> StoredItems.encode(new ItemStack[] {item}));

    private final Set<String> reserved = ConcurrentHashMap.newKeySet();
    private final Map<String, View> open = new ConcurrentHashMap<>();
    private final Map<String, UnsavedContents> unsaved = new ConcurrentHashMap<>();
    private final Map<String, CompletableFuture<Boolean>> saving = new ConcurrentHashMap<>();

    /**
     * Creates the sessions, with the contents an earlier run could not store. They are stored by the first
     * {@link #refresh}, and their backpacks stay closed until then.
     *
     * @param database  Where backpacks are stored.
     * @param scheduler The server's scheduler.
     * @param backup    Keeps contents that could not be stored.
     * @param logger    Hears about contents that could not be stored.
     */
    public BackpackSessions(IMCBackpackDB database, PlatformScheduler scheduler, UnsavedBackpacks backup, Logger logger) {
        this.database = database;
        this.scheduler = scheduler;
        this.backup = backup;
        this.logger = logger;
        for (UnsavedContents left : backup.readAll()) {
            reserved.add(left.uuid());
            unsaved.put(left.uuid(), left);
        }
    }

    /**
     * Reserves a backpack on this server.
     *
     * @param uuid The backpack.
     * @return False when it is in use or its last contents are still being stored.
     */
    boolean reserve(String uuid) {
        return reserved.add(uuid);
    }

    /**
     * Locks a reserved backpack for this server and reads it.
     *
     * @param uuid The backpack.
     * @return A future holding the backpack, or null when there is none. It fails when another server has it
     *         or the storage cannot be reached.
     */
    CompletableFuture<BackpackData> lock(String uuid) {
        return database.lock(uuid, holder);
    }

    /**
     * Gives up a reservation that opened nothing.
     *
     * @param uuid The backpack.
     */
    void release(String uuid) {
        open.remove(uuid);
        // The reservation goes last: a lock taken in between would be the one that is given back.
        database.unlock(uuid, holder).whenComplete((done, error) -> reserved.remove(uuid));
    }

    /**
     * Records the inventory a reserved backpack is shown in.
     *
     * @param uuid      The backpack.
     * @param inventory The inventory.
     * @param viewer    Who sees it.
     */
    void show(String uuid, Inventory inventory, Player viewer) {
        open.put(uuid, new View(inventory, viewer));
    }

    /**
     * Stores the contents of a backpack that was closed, then lets it be opened again. Items that do not fit
     * into the storage go back to the player. Runs on the player's thread.
     *
     * @param uuid      The backpack.
     * @param inventory The inventory it was shown in.
     * @param player    Who closed it.
     * @return A future holding whether the contents are stored; it never fails.
     */
    public CompletableFuture<Boolean> close(String uuid, Inventory inventory, Player player) {
        View view = open.get(uuid);
        if (view == null || view.inventory() != inventory || !open.remove(uuid, view)) {
            // Already stored: this inventory no longer stands for the backpack.
            return CompletableFuture.completedFuture(true);
        }
        keep(uuid, inventory, player);
        return store(uuid);
    }

    /**
     * Keeps the locks of this server from becoming stale and tries again to store what could not be stored.
     * Runs off the game threads.
     */
    public void refresh() {
        open.forEach((uuid, view) -> database.renew(uuid, holder).whenComplete((owned, error) -> {
            if (Boolean.FALSE.equals(owned) && open.get(uuid) == view) {
                logger.severe("Another server took over backpack " + uuid + " while it was open here.");
                scheduler.runForEntity(view.viewer(), view.viewer()::closeInventory);
            }
        }));
        unsaved.forEach((uuid, kept) ->
                database.renew(uuid, kept.holder()).whenComplete((owned, error) -> store(uuid)));
    }

    /**
     * Closes every open backpack and stores all contents, before the database closes. What still cannot be
     * stored is in the local database of MCLibs, and the next start stores it.
     *
     * @param timeout How long to wait for the database.
     */
    public void shutdown(Duration timeout) {
        open.forEach((uuid, view) -> {
            // A server that keeps running must not leave an inventory open that nothing stores.
            List.copyOf(view.inventory().getViewers()).stream().filter(scheduler::owns)
                    .forEach(HumanEntity::closeInventory);
            if (open.remove(uuid, view)) {
                keep(uuid, view.inventory(), scheduler.owns(view.viewer()) ? view.viewer() : null);
            }
        });
        // On disk before the wait, which a server that is killed never ends.
        unsaved.values().forEach(backup::write);
        try {
            CompletableFuture.allOf(unsaved.keySet().stream().map(this::store).toArray(CompletableFuture[]::new))
                    .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException | ExecutionException e) {
            logger.log(Level.SEVERE, "Not every backpack could be stored in time.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        reserved.stream().filter(uuid -> !unsaved.containsKey(uuid)).forEach(this::release);
    }

    /**
     * Takes the contents out of a closed inventory. Without a player that may be touched here nothing can be
     * handed back, so contents that are too large are kept whole and only an item no text can hold is given up.
     */
    private void keep(String uuid, Inventory inventory, Player player) {
        String contents = player == null
                ? limit.fit(inventory.getContents(), Integer.MAX_VALUE,
                        item -> logger.severe("Backpack " + uuid + " held an item that cannot be written: " + item))
                : limit.fit(inventory.getContents(), BackpackData.MAX_CONTENT_LENGTH, item -> {
                    ItemEdits.giveOrDrop(player, item);
                    player.sendMessage(ChatColor.RED
                            + "An item is too large for the backpack and was given back to you.");
                });
        unsaved.put(uuid, new UnsavedContents(uuid, holder, contents));
    }

    /** Stores the kept contents of a backpack. A second call while the first runs answers with the first. */
    private CompletableFuture<Boolean> store(String uuid) {
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        CompletableFuture<Boolean> running = saving.putIfAbsent(uuid, result);
        if (running != null) {
            return running;
        }
        UnsavedContents kept = unsaved.get(uuid);
        if (kept == null) {
            saving.remove(uuid);
            return CompletableFuture.completedFuture(true);
        }
        attempt(kept).exceptionally(error -> Outcome.FAILED).thenAccept(outcome -> {
            finish(kept, outcome);
            result.complete(outcome == Outcome.STORED);
        });
        return result;
    }

    private CompletableFuture<Outcome> attempt(UnsavedContents kept) {
        return database.save(kept.uuid(), kept.contents(), kept.holder()).thenCompose(stored -> stored
                ? CompletableFuture.completedFuture(Outcome.STORED)
                : database.open(kept.uuid()).thenApply(data -> {
                    if (data == null) {
                        return Outcome.FAILED;
                    }
                    // An earlier try may have been stored although its answer was lost.
                    return kept.contents().equals(data.getContent()) ? Outcome.STORED : Outcome.REPLACED;
                }));
    }

    private void finish(UnsavedContents kept, Outcome outcome) {
        String uuid = kept.uuid();
        switch (outcome) {
            case STORED -> backup.delete(uuid);
            case REPLACED -> backup.putAside(kept);
            case FAILED -> {
                backup.write(kept);
                logger.severe("The contents of backpack " + uuid + " could not be stored. The backpack stays closed "
                        + "while the server tries again.");
            }
        }
        if (outcome != Outcome.FAILED) {
            unsaved.remove(uuid);
        }
        saving.remove(uuid);
        if (outcome != Outcome.FAILED) {
            reserved.remove(uuid);
        }
    }

    private enum Outcome { STORED, REPLACED, FAILED }

    private record View(Inventory inventory, Player viewer) {
    }
}
