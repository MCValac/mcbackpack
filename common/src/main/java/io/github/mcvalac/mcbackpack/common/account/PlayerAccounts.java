package io.github.mcvalac.mcbackpack.common.account;

import io.github.mcvalac.mcbackpack.api.model.Account;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Turns a player into the account their backpacks belong to.
 * <p>
 * A player's account is {@code player} + their UUID. MCIdentity keeps one character per
 * player UUID, wearing one profession at a time, so the profession worn never changes the
 * account. The owner is a record, not a lock: a backpack opens for whoever holds it.
 * </p>
 */
public interface PlayerAccounts {

    /**
     * Resolves a player's account.
     *
     * @param playerUuid The player.
     * @return A future holding the account; it never completes exceptionally.
     */
    CompletableFuture<Account> of(UUID playerUuid);

    /**
     * Names the account type players resolve to.
     *
     * @return {@code player}.
     */
    String type();

    /**
     * Players are their own accounts.
     *
     * @return The player resolver.
     */
    static PlayerAccounts players() {
        return new PlayerAccounts() {
            @Override
            public CompletableFuture<Account> of(UUID playerUuid) {
                return CompletableFuture.completedFuture(Account.player(playerUuid));
            }

            @Override
            public String type() {
                return Account.PLAYER;
            }
        };
    }
}
