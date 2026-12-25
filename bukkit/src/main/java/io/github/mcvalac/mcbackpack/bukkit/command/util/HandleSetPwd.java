package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.command.HeldBackpackCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.util.Replies;
import io.github.mcvalac.mcbackpack.bukkit.password.PasswordDialog;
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
     * @param dialog   Asks for passwords.
     * @param keys     The item keys.
     */
    public HandleSetPwd(MCBackpackProvider provider, PasswordDialog dialog, BackpackKeys keys) {
        super(provider, dialog, keys);
    }

    @Override
    protected void change(Player player, BackpackData data) {
        if (data.isLocked()) {
            player.sendMessage(ChatColor.RED + "This backpack already has a password.");
            player.sendMessage(ChatColor.GRAY + "Use /bp changepwd or /bp deletepwd.");
            return;
        }
        dialog.ask(player, data.getUuid(), "Type the new password of this backpack in chat", password ->
                Replies.send(player, provider.setPwd(data.getUuid(), password),
                        "Backpack password set.", "The password could not be set. Please try again."));
    }

    @Override
    public String getHelp() {
        return "- Set a password on the held backpack";
    }
}
