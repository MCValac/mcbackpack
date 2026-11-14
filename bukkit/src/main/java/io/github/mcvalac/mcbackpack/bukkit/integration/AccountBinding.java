package io.github.mcvalac.mcbackpack.bukkit.integration;

import io.github.mcvalac.mcbackpack.common.account.PlayerAccounts;
import org.bukkit.plugin.Plugin;

/**
 * Decides once, on enable, which account a player's backpacks belong to.
 * <p>
 * They belong to the player. MCIdentity keeps one character per player UUID, wearing one
 * profession at a time, so the profession worn never changes a backpack's owner.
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
        plugin.getLogger().info("Backpacks belong to player accounts.");
        return PlayerAccounts.players();
    }
}
