package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.command.HeldBackpackCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * {@code /bp deletepwd}: removes the password of the held backpack. An operator needs no
 * password.
 */
public class HandleDeletePwd extends HeldBackpackCommand {

    /**
     * Creates the subcommand.
     *
     * @param provider Where backpacks are stored.
     * @param keys     The item keys.
     */
    public HandleDeletePwd(MCBackpackProvider provider, BackpackKeys keys) {
        super(provider, keys);
    }

    @Override
    protected int requiredArguments(Player player) {
        return player.isOp() ? 0 : 1;
    }

    @Override
    protected String usage() {
        return "/bp deletepwd <password>";
    }

    @Override
    protected void change(Player player, String[] args, BackpackData data) {
        if (!requirePassword(player, data)) {
            return;
        }
        // Null removes the password without a check.
        provider.deletePwd(data.getUuid(), player.isOp() ? null : args[0]).thenAccept(removed -> player.sendMessage(removed
                ? ChatColor.GREEN + "Backpack password removed."
                : ChatColor.RED + "Incorrect password"));
    }

    @Override
    public String getHelp() {
        return "<password> - Unlock held backpack";
    }
}
