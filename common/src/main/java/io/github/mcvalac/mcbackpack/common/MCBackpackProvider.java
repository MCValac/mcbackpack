package io.github.mcvalac.mcbackpack.common;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.common.db.BackpackEdit;
import io.github.mcvalac.mcbackpack.common.db.BackpackRemoval;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * The one API of MCBackpack. Get it from Bukkit's services manager:
 * {@code getServer().getServicesManager().load(MCBackpackProvider.class)}, which gives null
 * while MCBackpack is not running.
 *
 * <p>Every function returns at once and may be called on a game thread. A future completes
 * on a storage thread (or at once on the calling thread for a null owner), so go back to the
 * player's scheduler before you use the Bukkit API.</p>
 *
 * <p>A change ({@code create}, {@code setPwd}, {@code edit}, {@code delete}, {@code setTexture}) completes
 * exceptionally when it was not stored, also when no such backpack exists. Every other future
 * answers null, false or an empty list when the backend cannot be read.</p>
 */
public final class MCBackpackProvider {

    private final IMCBackpackDB database;

    /**
     * Creates the provider. Only MCBackpack does this.
     *
     * @param database Where backpacks are stored.
     */
    public MCBackpackProvider(IMCBackpackDB database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    /**
     * Creates a backpack record. It does not give anyone an item.
     *
     * @param uuid    The identifier of the new backpack.
     * @param texture The Base64 head texture of the item; empty for none.
     * @param size    The number of slots, a multiple of 9 from 9 to 54.
     * @param owner   The account the backpack belongs to; null for a backpack the first account
     *                that opens it claims.
     * @return A future that completes once the record is stored, and fails when it was not.
     */
    public CompletableFuture<Void> create(String uuid, String texture, int size, Account owner) {
        return database.create(uuid, texture, size, owner);
    }

    /**
     * Records an owner on a backpack that has none. An owner that is already there stays.
     *
     * @param uuid  The backpack.
     * @param owner The account to record.
     * @return A future holding true when the owner was recorded.
     */
    public CompletableFuture<Boolean> claim(String uuid, Account owner) {
        return database.claim(uuid, owner);
    }

    /**
     * Lists the backpacks an account owns, oldest first.
     *
     * @param owner The account.
     * @param limit The most backpacks to return, at least 1.
     * @return A future holding the backpacks; empty when there are none or the backend cannot be read.
     */
    public CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit) {
        return database.listByAccount(owner, limit);
    }

    /**
     * Reads a backpack. It opens no inventory.
     *
     * @param uuid The backpack.
     * @return A future holding the backpack, or null when there is none or the backend cannot be read.
     */
    public CompletableFuture<BackpackData> open(String uuid) {
        return database.open(uuid);
    }

    /**
     * Sets or replaces the password of a backpack. The old password is not checked.
     *
     * @param uuid     The backpack.
     * @param password The password as typed; it is stored hashed.
     * @return A future that completes once it is stored, and fails when it was not.
     */
    public CompletableFuture<Void> setPwd(String uuid, String password) {
        return database.setPwd(uuid, password);
    }

    /**
     * Checks a password.
     *
     * @param uuid  The backpack.
     * @param input The password as typed.
     * @return A future holding true when it matches or the backpack has no password.
     */
    public CompletableFuture<Boolean> checkPwd(String uuid, String input) {
        return database.checkPwd(uuid, input);
    }

    /**
     * Removes the password of a backpack.
     *
     * @param uuid  The backpack.
     * @param input The password as typed; null removes it without a check.
     * @return A future holding true when the backpack has no password now because of this call.
     */
    public CompletableFuture<Boolean> deletePwd(String uuid, String input) {
        return database.deletePwd(uuid, input);
    }

    /**
     * Changes the contents of a backpack nobody has open. No server can open it while your
     * function runs, so what you read is what is replaced.
     *
     * @param uuid   The backpack.
     * @param change Gets the stored contents, null for a backpack never filled, and answers the new
     *               ones, at most {@link BackpackData#MAX_CONTENT_LENGTH} characters. Read and make them with
     *               {@code StoredItems} of MCLibs. It runs on a storage thread, and when it throws
     *               nothing changes.
     * @return A future that completes once they are stored, and fails when they were not; with a
     *         {@code BackpackLockedException} while the backpack is in use on any server.
     */
    public CompletableFuture<Void> edit(String uuid, UnaryOperator<String> change) {
        return BackpackEdit.run(database, uuid, change);
    }

    /**
     * Deletes a backpack nobody has open, with its contents, for good. It does not take the item from a player.
     *
     * @param uuid    The backpack.
     * @param allowed Looks at the backpack under its lock and says whether it may go. It runs on a storage thread.
     * @return A future holding false when {@code allowed} said no. It fails when nothing was deleted; with a
     *         {@code BackpackLockedException} while the backpack is in use on any server.
     */
    public CompletableFuture<Boolean> delete(String uuid, Predicate<BackpackData> allowed) {
        return BackpackRemoval.run(database, uuid, allowed);
    }

    /**
     * Replaces the stored texture of a backpack. It does not change an item a player holds.
     *
     * @param uuid    The backpack.
     * @param texture The Base64 head texture.
     * @return A future that completes once it is stored, and fails when it was not.
     */
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        return database.setTexture(uuid, texture);
    }
}
