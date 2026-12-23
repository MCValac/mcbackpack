package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.command.HeldBackpackCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.util.Replies;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * {@code /bp changepwd}: replaces the password of the held backpack.
 */
public class HandleChangePwd extends HeldBackpackCommand {

    /**
     * Creates the subcommand.
     *
     * @param provider Where backpacks are stored.
     * @param keys     The item keys.
     */
    public HandleChangePwd(MCBackpackProvider provider, BackpackKeys keys) {
        super(provider, keys);
    }

    @Override
    protected int requiredArguments(Player player) {
        return 2;
    }

    @Override
    protected String usage() {
        return "/bp changepwd <old_password> <new_password>";
    }

    @Override
    protected void change(Player player, String[] args, BackpackData data) {
        if (!requirePassword(player, data)) {
            return;
        }
        provider.checkPwd(data.getUuid(), args[0]).thenAccept(valid -> {
            if (!valid) {
                player.sendMessage(ChatColor.RED + "Old password is incorrect.");
                return;
            }
            Replies.send(player, provider.changePwd(data.getUuid(), args[1]),
                    "Backpack password changed.", "The password could not be changed. Please try again.");
        });
    }

    @Override
    public String getHelp() {
        return "<old> <new> - Change password for held backpack";
    }
}
