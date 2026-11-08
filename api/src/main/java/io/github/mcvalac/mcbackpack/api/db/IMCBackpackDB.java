package io.github.mcvalac.mcbackpack.api.db;

import io.github.mcvalac.mcbackpack.api.model.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Interface defining the contract for database operations related to backpack storage.
 * <p>
 * Implementations should handle the low-level data persistence (SQL, Flatfile, etc.)
 * efficiently, utilizing asynchronous patterns where appropriate.
 * </p>
 */
public interface IMCBackpackDB {

    /**
     * Creates a new backpack record in the database.
     *
     * @param uuid    The unique identifier for the backpack.
     * @param texture The Base64 encoded texture string for the backpack's item icon.
     * @param size    The size of the backpack (number of slots).
     * @return A {@link CompletableFuture} representing the completion of the creation operation.
     */
    CompletableFuture<Void> create(String uuid, String texture, int size);

    /**
     * Creates a new backpack record owned by an account.
     * <p>
     * The default ignores the owner and delegates to {@link #create(String, String, int)},
     * so a backend written before accounts were recorded keeps working.
     * </p>
     *
     * @param uuid    The unique identifier for the backpack.
     * @param texture The Base64 encoded texture string for the backpack's item icon.
     * @param size    The size of the backpack (number of slots).
     * @param owner   The account the backpack belongs to.
     * @return A {@link CompletableFuture} that completes when the record is written.
     */
    default CompletableFuture<Void> create(String uuid, String texture, int size, Account owner) {
        return create(uuid, texture, size);
    }

    /**
     * Records an owner on a backpack that has none yet, which is how a backpack created
     * before accounts were recorded is migrated. A backpack that already has an owner is
     * left as it is.
     *
     * @param uuid  The unique identifier of the backpack.
     * @param owner The account to record.
     * @return A {@link CompletableFuture} holding {@code true} when the owner was recorded;
     *         the default records nothing and holds {@code false}.
     */
    default CompletableFuture<Boolean> claim(String uuid, Account owner) {
        return CompletableFuture.completedFuture(false);
    }

    /**
     * Lists the backpacks an account owns, oldest first.
     *
     * @param owner The account.
     * @param limit The most backpacks to return.
     * @return A {@link CompletableFuture} holding the backpacks; the default holds none.
     */
    default CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit) {
        return CompletableFuture.completedFuture(List.of());
    }

    /**
     * Loads backpack data associated with the given UUID.
     * Default implementation delegates to the player-tracked open method with a null player.
     *
     * @param uuid The unique identifier of the backpack to load.
     * @return A {@link CompletableFuture} containing the {@link BackpackData} if found, or null if not present.
     */
    default CompletableFuture<BackpackData> open(String uuid) {
        return open(uuid, null);
    }

    /**
     * Loads backpack data with player tracking.
     *
     * @param uuid       The unique identifier of the backpack to load.
     * @param playerUuid The unique identifier of the acting player.
     * @return A {@link CompletableFuture} containing the {@link BackpackData} if found.
     */
    CompletableFuture<BackpackData> open(String uuid, String playerUuid);
    
    /**
     * Updates the password hash for a specific backpack.
     *
     * @param uuid    The unique identifier of the backpack.
     * @param pwdHash The new hashed password string to store.
     * @return A {@link CompletableFuture} representing the completion of the update operation.
     */
    CompletableFuture<Void> setPwd(String uuid, String pwdHash);
    
    /**
     * Verifies if the provided input matches the stored password hash.
     *
     * @param uuid      The unique identifier of the backpack.
     * @param inputHash The raw input or hash to compare against the stored credentials.
     * @return A {@link CompletableFuture} containing {@code true} if the password is correct, {@code false} otherwise.
     */
    CompletableFuture<Boolean> checkPwd(String uuid, String inputHash);
    
    /**
     * Changes the password for a specific backpack to a new hash.
     *
     * @param uuid    The unique identifier of the backpack.
     * @param newHash The new hashed password string.
     * @return A {@link CompletableFuture} representing the completion of the update operation.
     */
    CompletableFuture<Void> changePwd(String uuid, String newHash);
    
    /**
     * Removes the password protection from a backpack if the input credential matches.
     *
     * @param uuid      The unique identifier of the backpack.
     * @param inputHash The credential required to authorize the removal.
     * @return A {@link CompletableFuture} containing {@code true} if the password was successfully removed, {@code false} otherwise.
     */
    CompletableFuture<Boolean> deletePwd(String uuid, String inputHash);
    
    /**
     * Saves the serialized inventory content to the database.
     * Default implementation delegates to the player-tracked save method with a null player.
     *
     * @param uuid          The unique identifier of the backpack.
     * @param contentBase64 The Base64 encoded string representing the inventory's contents.
     * @return A {@link CompletableFuture} representing the completion of the save operation.
     */
    default CompletableFuture<Void> save(String uuid, String contentBase64) {
        return save(uuid, contentBase64, null);
    }

    /**
     * Saves the serialized inventory content with player tracking.
     *
     * @param uuid          The unique identifier of the backpack.
     * @param contentBase64 The Base64 encoded string representing the inventory's contents.
     * @param playerUuid    The unique identifier of the acting player.
     * @return A {@link CompletableFuture} representing the completion of the save operation.
     */
    CompletableFuture<Void> save(String uuid, String contentBase64, String playerUuid);

    /**
     * Updates the texture string for a specific backpack.
     *
     * @param uuid    The unique identifier of the backpack.
     * @param texture The new Base64 texture string.
     * @return A {@link CompletableFuture} representing the completion of the update operation.
     */
    CompletableFuture<Void> setTexture(String uuid, String texture);
    
    /**
     * Indicates whether this backend talks to a remote server that can be temporarily
     * unreachable — for example the central REST server while it is still cold-booting.
     * <p>
     * Local backends (SQLite, MySQL, PostgreSQL, MongoDB) are reachable as soon as they are
     * constructed and return {@code false}; only remote backends need liveness polling.
     * </p>
     *
     * @return {@code true} if this backend should be liveness-polled, {@code false} otherwise.
     */
    default boolean isRemote() {
        return false;
    }

    /**
     * Performs a lightweight liveness probe against the backend.
     * <p>
     * Local backends are always considered reachable once constructed. Remote backends
     * override this to ping their server so callers can detect an outage (such as a cold
     * boot) before attempting real work.
     * </p>
     *
     * @return a {@link CompletableFuture} resolving to {@code true} when the backend is
     *         reachable, {@code false} otherwise. The future never completes exceptionally.
     */
    default CompletableFuture<Boolean> healthCheck() {
        return CompletableFuture.completedFuture(true);
    }

    /**
     * Closes the database connection and releases associated resources.
     */
    void close();
}
