package io.github.mcvalac.mcbackpack.common.db;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A database that keeps track of the changes still running: it logs those that fail, and
 * waits for them before it closes, so a stopping server does not cut off a save.
 */
public final class TrackedBackpackDB implements IMCBackpackDB {

    private static final Logger LOGGER = Logger.getLogger("MCBackpack");
    private static final long CLOSE_TIMEOUT_SECONDS = 30;

    /** The changes the database has not finished. */
    private final Set<CompletableFuture<?>> running = ConcurrentHashMap.newKeySet();

    private final IMCBackpackDB database;

    /**
     * Wraps a database.
     *
     * @param database The database that does the work.
     */
    public TrackedBackpackDB(IMCBackpackDB database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size, Account owner) {
        return track(uuid, database.create(uuid, texture, size, owner));
    }

    @Override
    public CompletableFuture<Boolean> claim(String uuid, Account owner) {
        return track(uuid, database.claim(uuid, owner));
    }

    @Override
    public CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit) {
        return database.listByAccount(owner, limit);
    }

    @Override
    public CompletableFuture<BackpackData> open(String uuid) {
        return database.open(uuid);
    }

    @Override
    public CompletableFuture<Void> setPwd(String uuid, String password) {
        return track(uuid, database.setPwd(uuid, password));
    }

    @Override
    public CompletableFuture<Boolean> checkPwd(String uuid, String input) {
        return database.checkPwd(uuid, input);
    }

    @Override
    public CompletableFuture<Boolean> deletePwd(String uuid, String input) {
        return track(uuid, database.deletePwd(uuid, input));
    }

    @Override
    public CompletableFuture<BackpackData> lock(String uuid, String holder) {
        return database.lock(uuid, holder);
    }

    @Override
    public CompletableFuture<Boolean> renew(String uuid, String holder) {
        return database.renew(uuid, holder);
    }

    @Override
    public CompletableFuture<Void> unlock(String uuid, String holder) {
        return track(uuid, database.unlock(uuid, holder));
    }

    @Override
    public CompletableFuture<Boolean> save(String uuid, String contentBase64, String holder) {
        return track(uuid, database.save(uuid, contentBase64, holder));
    }

    @Override
    public CompletableFuture<Boolean> delete(String uuid, String holder) {
        return track(uuid, database.delete(uuid, holder));
    }

    @Override
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        return track(uuid, database.setTexture(uuid, texture));
    }

    @Override
    public boolean isRemote() {
        return database.isRemote();
    }

    @Override
    public CompletableFuture<Boolean> healthCheck() {
        return database.healthCheck();
    }

    /** Waits for the changes still running, then closes the database. */
    @Override
    public void close() {
        try {
            CompletableFuture.allOf(running.toArray(CompletableFuture[]::new))
                    .get(CLOSE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            // The change that failed was logged when it did.
        } catch (TimeoutException e) {
            LOGGER.severe("Closing the backpack database with " + running.size() + " changes still running.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        database.close();
    }

    /** Logs a change that fails, and keeps {@link #close()} waiting for it until it ends. */
    private <T> CompletableFuture<T> track(String uuid, CompletableFuture<T> change) {
        running.add(change);
        change.whenComplete((result, error) -> {
            running.remove(change);
            if (error != null) {
                LOGGER.log(Level.SEVERE, "Could not store a change of backpack " + uuid, error);
            }
        });
        return change;
    }
}
