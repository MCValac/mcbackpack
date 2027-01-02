package io.github.mcvalac.mcbackpack.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** An in-memory server port. */
final class FakePort implements BackpackToolPort {

    final List<UUID> online = new ArrayList<>();
    final List<BackpackSummary> owned = new ArrayList<>();
    Optional<BackpackSummary> held = Optional.empty();
    boolean failing;
    int lastLimit;

    @Override
    public CompletableFuture<Boolean> isOnlinePlayer(UUID playerUuid) {
        return CompletableFuture.completedFuture(online.contains(playerUuid));
    }

    @Override
    public CompletableFuture<String> give(String playerName, int size) {
        return CompletableFuture.completedFuture(playerName + " " + size);
    }

    @Override
    public CompletableFuture<List<BackpackSummary>> ownedBackpacks(UUID playerUuid, int limit) {
        lastLimit = limit;
        if (failing) {
            return CompletableFuture.failedFuture(new IllegalStateException("down"));
        }
        return CompletableFuture.completedFuture(List.copyOf(owned));
    }

    @Override
    public CompletableFuture<Optional<BackpackSummary>> heldBackpack(UUID playerUuid) {
        if (failing) {
            return CompletableFuture.failedFuture(new IllegalStateException("down"));
        }
        return CompletableFuture.completedFuture(held);
    }

    @Override
    public CompletableFuture<String> editHeld(UUID playerUuid, String texture, String name) {
        return CompletableFuture.completedFuture("edit " + texture + " " + name);
    }

    @Override
    public CompletableFuture<String> deleteHeld(UUID playerUuid, boolean withItems) {
        return CompletableFuture.completedFuture("delete " + withItems);
    }
}
