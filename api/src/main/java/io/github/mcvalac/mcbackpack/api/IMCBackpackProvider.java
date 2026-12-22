package io.github.mcvalac.mcbackpack.api;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The primary service provider interface for the MCBackpack system.
 * <p>
 * This interface acts as a high-level abstraction layer over the database, allowing
 * plugins to interact with backpack data without dealing directly with the underlying
 * storage implementation.
 * </p>
 * <p>
 * A future of a change ({@code create}, {@code setPwd}, {@code changePwd}, {@code save},
 * {@code setTexture}) completes exceptionally when the change was not stored, so handle the
 * failure before you treat items or a password as saved. Every other future answers null,
 * false or an empty list when the backend cannot be read.
 * </p>
 */
public interface IMCBackpackProvider {

    /**
     * Initiates the creation of a new backpack.
     *
     * @param uuid    The unique identifier for the new backpack.
     * @param texture The texture string for the backpack item.
     * @param size    The storage capacity of the backpack.
     * @return A {@link CompletableFuture} that completes when the creation is finished.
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
     * Retrieves the data for an existing backpack.
     *
     * @param uuid The unique identifier of the backpack.
     * @return A {@link CompletableFuture} containing the {@link BackpackData} if found.
     */
    CompletableFuture<BackpackData> open(String uuid);

    /**
     * Sets a password for a backpack.
     *
     * @param uuid     The unique identifier of the backpack.
     * @param password The password as typed; the backend hashes it.
     * @return A {@link CompletableFuture} that completes when the password is set.
     */
    CompletableFuture<Void> setPwd(String uuid, String password);

    /**
     * Validates an input credential against the stored password.
     *
     * @param uuid  The unique identifier of the backpack.
     * @param input The password as typed.
     * @return A {@link CompletableFuture} containing {@code true} if valid, {@code false} otherwise.
     */
    CompletableFuture<Boolean> checkPwd(String uuid, String input);

    /**
     * Changes an existing password to a new one.
     *
     * @param uuid        The unique identifier of the backpack.
     * @param newPassword The new password as typed.
     * @return A {@link CompletableFuture} that completes when the password is updated.
     */
    default CompletableFuture<Void> changePwd(String uuid, String newPassword) {
        return setPwd(uuid, newPassword);
    }

    /**
     * Deletes the password protection from a backpack.
     *
     * @param uuid  The unique identifier of the backpack.
     * @param input The password as typed; null removes it without a check.
     * @return A {@link CompletableFuture} containing {@code true} if the operation was successful.
     */
    CompletableFuture<Boolean> deletePwd(String uuid, String input);

    /**
     * Persists the current inventory state of a backpack.
     *
     * @param uuid          The unique identifier of the backpack.
     * @param contentBase64 The serialized inventory data.
     * @return A {@link CompletableFuture} that completes when the data is saved.
     */
    CompletableFuture<Void> save(String uuid, String contentBase64);

    /**
     * Updates the texture of a backpack.
     *
     * @param uuid    The unique identifier of the backpack.
     * @param texture The new texture string.
     * @return A {@link CompletableFuture} that completes when the texture is updated.
     */
    CompletableFuture<Void> setTexture(String uuid, String texture);

    /**
     * Shuts down the provider and closes any underlying connections.
     */
    void close();
}
