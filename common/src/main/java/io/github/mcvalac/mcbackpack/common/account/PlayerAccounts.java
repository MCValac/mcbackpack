package io.github.mcvalac.mcbackpack.common.account;

import io.github.mcvalac.mcbackpack.api.model.Account;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Turns a player into the account their backpacks belong to.
 * <p>
 * MCIdentity is optional. Without it, a player's account is {@code player} + their UUID.
 * With it bound, it is {@code identity} + the identity they have equipped. The owner is a
 * record, not a lock — a backpack opens for whoever holds it — so whenever the identity
 * cannot be read (MCIdentity not ready, no identity equipped, a failed lookup) the player
 * account is used instead of refusing.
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
     * @return {@code player} or {@code identity}.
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

    /**
     * Players resolve to their active identity, or to themselves when it cannot be read.
     *
     * @param identities The MCIdentity lookup.
     * @return The identity resolver.
     */
    static PlayerAccounts identities(IdentitySource identities) {
        Objects.requireNonNull(identities, "identities");
        return new PlayerAccounts() {
            @Override
            public CompletableFuture<Account> of(UUID playerUuid) {
                Account player = Account.player(playerUuid);
                if (!identities.isAvailable()) {
                    return CompletableFuture.completedFuture(player);
                }
                try {
                    return identities.activeIdentity(playerUuid)
                            .thenApply(identity -> identity.map(Account::identity).orElse(player))
                            .exceptionally(ex -> player);
                } catch (RuntimeException e) {
                    return CompletableFuture.completedFuture(player);
                }
            }

            @Override
            public String type() {
                return Account.IDENTITY;
            }
        };
    }
}
