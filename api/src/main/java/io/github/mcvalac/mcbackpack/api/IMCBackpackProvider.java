package io.github.mcvalac.mcbackpack.api;

import io.github.mcvalac.mcbackpack.api.model.Account;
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
     * Retrieves the data for an existing backpack.
     * Default implementation delegates to the player-tracked open method with a null player.
     *
     * @param uuid The unique identifier of the backpack.
     * @return A {@link CompletableFuture} containing the {@link BackpackData} if found.
     */
    default CompletableFuture<BackpackData> open(String uuid) {
        return open(uuid, null);
    }

    /**
     * Retrieves the data for an existing backpack with player tracking.
     *
     * @param uuid       The unique identifier of the backpack.
     * @param playerUuid The unique identifier of the player opening the backpack.
     * @return A {@link CompletableFuture} containing the {@link BackpackData} if found.
     */
    CompletableFuture<BackpackData> open(String uuid, String playerUuid);

    /**
     * Sets a password for a backpack.
     *
     * @param uuid    The unique identifier of the backpack.
     * @param pwdHash The hashed password to set.
     * @return A {@link CompletableFuture} that completes when the password is set.
     */
    CompletableFuture<Void> setPwd(String uuid, String pwdHash);

    /**
     * Validates an input credential against the stored password.
     *
     * @param uuid      The unique identifier of the backpack.
     * @param inputHash The credential to check.
     * @return A {@link CompletableFuture} containing {@code true} if valid, {@code false} otherwise.
     */
    CompletableFuture<Boolean> checkPwd(String uuid, String inputHash);

    /**
     * Changes an existing password to a new one.
     *
     * @param uuid    The unique identifier of the backpack.
     * @param newHash The new hashed password.
     * @return A {@link CompletableFuture} that completes when the password is updated.
     */
    CompletableFuture<Void> changePwd(String uuid, String newHash);

    /**
     * Deletes the password protection from a backpack.
     *
     * @param uuid      The unique identifier of the backpack.
     * @param inputHash The credential required to verify ownership before deletion.
     * @return A {@link CompletableFuture} containing {@code true} if the operation was successful.
     */
    CompletableFuture<Boolean> deletePwd(String uuid, String inputHash);

    /**
     * Persists the current inventory state of a backpack.
     * Default implementation delegates to the player-tracked save method with a null player.
     *
     * @param uuid          The unique identifier of the backpack.
     * @param contentBase64 The serialized inventory data.
     * @return A {@link CompletableFuture} that completes when the data is saved.
     */
    default CompletableFuture<Void> save(String uuid, String contentBase64) {
        return save(uuid, contentBase64, null);
    }

    /**
     * Persists the current inventory state of a backpack with player tracking.
     *
     * @param uuid          The unique identifier of the backpack.
     * @param contentBase64 The serialized inventory data.
     * @param playerUuid    The unique identifier of the player saving the backpack.
     * @return A {@link CompletableFuture} that completes when the data is saved.
     */
    CompletableFuture<Void> save(String uuid, String contentBase64, String playerUuid);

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
