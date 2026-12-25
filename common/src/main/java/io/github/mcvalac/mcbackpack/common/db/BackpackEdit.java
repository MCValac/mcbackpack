package io.github.mcvalac.mcbackpack.common.db;

import io.github.mcvalac.mcbackpack.api.db.BackpackLockedException;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.UnaryOperator;

/**
 * Changes the contents of a backpack nobody has open, under its lock.
 */
public final class BackpackEdit {

    private BackpackEdit() {
    }

    /**
     * Locks a backpack, changes its contents and gives the lock back.
     *
     * @param database Where backpacks are stored.
     * @param uuid     The backpack.
     * @param change   Turns the stored contents, null for none, into the new ones.
     * @return A future that completes once the contents are stored, and fails when they were not.
     */
    public static CompletableFuture<Void> run(IMCBackpackDB database, String uuid, UnaryOperator<String> change) {
        String holder = UUID.randomUUID().toString();
        return database.lock(uuid, holder)
                .thenCompose(data -> database.save(uuid, changed(uuid, data, change), holder))
                .thenAccept(stored -> {
                    if (!stored) {
                        throw new BackpackLockedException(uuid);
                    }
                })
                .whenComplete((done, error) -> {
                    if (error != null) {
                        database.unlock(uuid, holder);
                    }
                });
    }

    private static String changed(String uuid, BackpackData data, UnaryOperator<String> change) {
        if (data == null) {
            throw new IllegalStateException("No backpack " + uuid);
        }
        String contents = change.apply(data.getContent());
        if (contents != null && contents.length() > BackpackData.MAX_CONTENT_LENGTH) {
            throw new IllegalArgumentException("The contents of backpack " + uuid + " are too large");
        }
        return contents;
    }
}
