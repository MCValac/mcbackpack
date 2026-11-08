package io.github.mcvalac.mcbackpack.common.account;

import io.github.mcvalac.mcbackpack.api.model.Account;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerAccountsTest {

    private static IdentitySource source(boolean available, CompletableFuture<Optional<UUID>> answer) {
        return new IdentitySource() {
            @Override
            public boolean isAvailable() {
                return available;
            }

            @Override
            public CompletableFuture<Optional<UUID>> activeIdentity(UUID playerUuid) {
                return answer;
            }
        };
    }

    @Test
    void playersAreTheirOwnAccounts() {
        UUID player = UUID.randomUUID();
        assertEquals(Account.player(player), PlayerAccounts.players().of(player).join());
        assertEquals(Account.PLAYER, PlayerAccounts.players().type());
    }

    @Test
    void anEquippedIdentityIsTheAccount() {
        UUID identity = UUID.randomUUID();
        PlayerAccounts accounts = PlayerAccounts.identities(
                source(true, CompletableFuture.completedFuture(Optional.of(identity))));
        assertEquals(Account.identity(identity), accounts.of(UUID.randomUUID()).join());
        assertEquals(Account.IDENTITY, accounts.type());
    }

    @Test
    void anUnreadableIdentityFallsBackToThePlayer() {
        UUID player = UUID.randomUUID();
        Account expected = Account.player(player);
        assertEquals(expected, PlayerAccounts.identities(
                source(false, CompletableFuture.completedFuture(Optional.of(UUID.randomUUID())))).of(player).join());
        assertEquals(expected, PlayerAccounts.identities(
                source(true, CompletableFuture.completedFuture(Optional.empty()))).of(player).join());
        assertEquals(expected, PlayerAccounts.identities(
                source(true, CompletableFuture.failedFuture(new IllegalStateException()))).of(player).join());
    }

    @Test
    void accountTypesAreChecked() {
        assertTrue(Account.isValidType("clan_2"));
        assertFalse(Account.isValidType("Player"));
        assertFalse(Account.isValidType("2fa"));
        assertFalse(Account.isValidType("a".repeat(51)));
        assertThrows(IllegalArgumentException.class, () -> new Account("bad-type", "x"));
        assertNull(Account.ofNullable(null, "x"));
        assertNull(Account.ofNullable("player", null));
        assertEquals(new Account("player", "x"), Account.ofNullable("player", "x"));
    }
}
