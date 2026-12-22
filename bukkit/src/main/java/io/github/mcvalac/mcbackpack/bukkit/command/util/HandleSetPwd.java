package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.command.HeldBackpackCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.util.Replies;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * {@code /bp setpwd}: puts a password on the held backpack.
 */
public class HandleSetPwd extends HeldBackpackCommand {

    /**
     * Creates the subcommand.
     *
     * @param provider Where backpacks are stored.
     * @param keys     The item keys.
     */
    public HandleSetPwd(MCBackpackProvider provider, BackpackKeys keys) {
        super(provider, keys);
    }

    @Override
    protected int requiredArguments(Player player) {
        return 1;
    }

    @Override
    protected String usage() {
        return "/bp setpwd <password>";
    }

    @Override
    protected void change(Player player, String[] args, BackpackData data) {
        if (data.isLocked()) {
            player.sendMessage(ChatColor.RED + "This backpack already has a password.");
            player.sendMessage(ChatColor.GRAY + "Use /bp changepwd or /bp deletepwd.");
            return;
        }
        Replies.send(player, provider.setPwd(data.getUuid(), args[0]),
                "Backpack password set.", "The password could not be set. Please try again.");
    }

    @Override
    public String getHelp() {
        return "<password> - Set password for held backpack";
    }
}
