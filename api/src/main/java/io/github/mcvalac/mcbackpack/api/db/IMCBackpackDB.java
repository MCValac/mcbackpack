package io.github.mcvalac.mcbackpack.api.db;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Interface defining the contract for database operations related to backpack storage.
 * <p>
 * Implementations should handle the low-level data persistence (SQL, Flatfile, etc.)
 * efficiently, utilizing asynchronous patterns where appropriate.
 * </p>
 * <p>
 * A future of a change ({@code create}, {@code setPwd}, {@code changePwd}, {@code save},
 * {@code setTexture}) completes exceptionally when the change was not stored, so handle the
 * failure before you treat items or a password as saved. Every other future answers null,
 * false or an empty list when the backend cannot be read.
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
    default CompletableFuture<Void> create(String uuid, String texture, int size) {
        return create(uuid, texture, size, null);
    }

    /**
     * Creates a new backpack record owned by an account.
     *
     * @param uuid    The unique identifier for the backpack.
     * @param texture The Base64 encoded texture string for the backpack's item icon.
     * @param size    The size of the backpack (number of slots).
     * @param owner   The account the backpack belongs to; null for a backpack the first account
     *                that opens it may claim.
     * @return A {@link CompletableFuture} that completes when the record is written.
     */
    CompletableFuture<Void> create(String uuid, String texture, int size, Account owner);

    /**
     * Records an owner on a backpack that has none yet, which is how a backpack created
     * without an owner gets one. A backpack that already has an owner is left as it is.
     *
     * @param uuid  The unique identifier of the backpack.
     * @param owner The account to record.
     * @return A {@link CompletableFuture} holding {@code true} when the owner was recorded.
     */
    CompletableFuture<Boolean> claim(String uuid, Account owner);

    /**
     * Lists the backpacks an account owns, oldest first.
     *
     * @param owner The account.
     * @param limit The most backpacks to return.
     * @return A {@link CompletableFuture} holding the backpacks.
     */
    CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit);

    /**
     * Loads backpack data associated with the given UUID.
     *
     * @param uuid The unique identifier of the backpack to load.
     * @return A {@link CompletableFuture} containing the {@link BackpackData} if found, or null if not present.
     */
    CompletableFuture<BackpackData> open(String uuid);

    /**
     * Sets the password of a specific backpack.
     *
     * @param uuid     The unique identifier of the backpack.
     * @param password The password as typed; the backend hashes it.
     * @return A {@link CompletableFuture} representing the completion of the update operation.
     */
    CompletableFuture<Void> setPwd(String uuid, String password);

    /**
     * Verifies if the provided input matches the stored password hash.
     *
     * @param uuid  The unique identifier of the backpack.
     * @param input The password as typed.
     * @return A {@link CompletableFuture} containing {@code true} if the password is correct, {@code false} otherwise.
     */
    CompletableFuture<Boolean> checkPwd(String uuid, String input);

    /**
     * Changes the password for a specific backpack.
     *
     * @param uuid        The unique identifier of the backpack.
     * @param newPassword The new password as typed.
     * @return A {@link CompletableFuture} representing the completion of the update operation.
     */
    default CompletableFuture<Void> changePwd(String uuid, String newPassword) {
        return setPwd(uuid, newPassword);
    }

    /**
     * Removes the password protection from a backpack if the input credential matches.
     *
     * @param uuid  The unique identifier of the backpack.
     * @param input The password as typed; null removes it without a check.
     * @return A {@link CompletableFuture} containing {@code true} if the password was successfully removed, {@code false} otherwise.
     */
    CompletableFuture<Boolean> deletePwd(String uuid, String input);

    /**
     * Saves the serialized inventory content to the database.
     *
     * @param uuid          The unique identifier of the backpack.
     * @param contentBase64 The Base64 encoded string representing the inventory's contents.
     * @return A {@link CompletableFuture} representing the completion of the save operation.
     */
    CompletableFuture<Void> save(String uuid, String contentBase64);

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
