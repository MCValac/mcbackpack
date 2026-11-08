package io.github.mcvalac.mcbackpack.bukkit.integration;

import io.github.mcvalac.mcbackpack.common.account.IdentitySource;
import io.github.mcvalac.mcbackpack.common.account.PlayerAccounts;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Decides once, on enable, which account a player's backpacks belong to.
 * <p>
 * MCIdentity is optional. Installed, a backpack belongs to the identity its creator has
 * equipped; not installed, it belongs to the player. A lookup that fails falls back to the
 * player account (see {@link PlayerAccounts#identities(IdentitySource)}).
 * </p>
 */
public final class AccountBinding {

    private AccountBinding() {
    }

    /**
     * Resolves the account source.
     *
     * @param plugin The MCBackpack plugin.
     * @return The resolver every listener and tool uses.
     */
    public static PlayerAccounts bind(Plugin plugin) {
        if (!MCIdentityHook.isPresent()) {
            plugin.getLogger().info(MCIdentityHook.PLUGIN_NAME
                    + " is not installed; backpacks belong to player accounts.");
            return PlayerAccounts.players();
        }
        plugin.getLogger().info("Found " + MCIdentityHook.PLUGIN_NAME
                + "; backpacks belong to the creator's active identity.");
        return PlayerAccounts.identities(new IdentitySource() {
            @Override
            public boolean isAvailable() {
                return MCIdentitySupport.isReady();
            }

            @Override
            public CompletableFuture<Optional<UUID>> activeIdentity(UUID playerUuid) {
                return MCIdentitySupport.activeIdentity(playerUuid);
            }
        });
    }
}
