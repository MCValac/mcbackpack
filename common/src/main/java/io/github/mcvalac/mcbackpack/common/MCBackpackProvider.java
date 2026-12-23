package io.github.mcvalac.mcbackpack.common;

import io.github.mcvalac.mcbackpack.api.IMCBackpackProvider;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Concrete implementation of the {@link IMCBackpackProvider} interface.
 * <p>
 * This class acts as the bridge between the high-level API and the low-level database layer.
 * It delegates all storage operations to the specific {@link IMCBackpackDB} implementation.
 * </p>
 */
public class MCBackpackProvider implements IMCBackpackProvider {

    /** Static singleton instance for global access. */
    private static MCBackpackProvider instance;

    private static final Logger LOGGER = Logger.getLogger("MCBackpack");
    private static final long CLOSE_TIMEOUT_SECONDS = 30;

    /** The changes the database has not finished. */
    private final Set<CompletableFuture<?>> running = ConcurrentHashMap.newKeySet();

    /** The underlying database implementation used for persistence. */
    private final IMCBackpackDB database;

    /**
     * Constructs the provider with a specific database implementation.
     *
     * @param database The database instance to use.
     */
    public MCBackpackProvider(IMCBackpackDB database) {
        this.database = database;
        instance = this; // Assign singleton
    }

    /**
     * Retrieves the singleton instance of the provider.
     *
     * @return The active provider instance, or {@code null} if not initialized yet.
     */
    public static MCBackpackProvider getProvider() {
        return instance;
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
    public CompletableFuture<Void> save(String uuid, String contentBase64) {
        return track(uuid, database.save(uuid, contentBase64));
    }

    @Override
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        return track(uuid, database.setTexture(uuid, texture));
    }

    /** Waits for the changes still running, then closes the database. */
    @Override
    public void close() {
        instance = null;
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
