package io.github.mcvalac.mcbackpack.common.db;

import io.github.mcvalac.mcbackpack.api.db.BackpackLockedException;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/**
 * Deletes a backpack nobody has open, under its lock.
 */
public final class BackpackRemoval {

    private BackpackRemoval() {
    }

    /**
     * Locks a backpack, looks at it and deletes it with its contents.
     *
     * @param database Where backpacks are stored.
     * @param uuid     The backpack.
     * @param allowed  Whether the backpack, as it is stored now, may be deleted.
     * @return A future holding false when it was not allowed. It fails when there is no such backpack or it is in use.
     */
    public static CompletableFuture<Boolean> run(IMCBackpackDB database, String uuid, Predicate<BackpackData> allowed) {
        String holder = UUID.randomUUID().toString();
        return database.lock(uuid, holder)
                .thenCompose(data -> {
                    if (data == null) {
                        throw new IllegalStateException("No backpack " + uuid);
                    }
                    return allowed.test(data) ? delete(database, uuid, holder)
                            : database.unlock(uuid, holder).thenApply(done -> false);
                })
                .whenComplete((done, error) -> {
                    if (error != null) {
                        database.unlock(uuid, holder);
                    }
                });
    }

    private static CompletableFuture<Boolean> delete(IMCBackpackDB database, String uuid, String holder) {
        return database.delete(uuid, holder).thenApply(deleted -> {
            if (!deleted) {
                throw new BackpackLockedException(uuid);
            }
            return true;
        });
    }
}
