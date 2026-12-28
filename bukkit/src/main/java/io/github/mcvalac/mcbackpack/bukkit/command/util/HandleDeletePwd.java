package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.command.HeldBackpackCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.password.PasswordDialog;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * {@code /bp deletepwd}: removes the password of the held backpack. An operator needs no
 * password.
 */
public class HandleDeletePwd extends HeldBackpackCommand {

    static final String PERMISSION = "mcbackpack.deletepwd";

    /**
     * Creates the subcommand.
     *
     * @param provider Where backpacks are stored.
     * @param dialog   Asks for passwords.
     * @param keys     The item keys.
     */
    public HandleDeletePwd(MCBackpackProvider provider, PasswordDialog dialog, BackpackKeys keys) {
        super(provider, dialog, keys);
    }

    @Override
    protected void change(Player player, BackpackData data) {
        if (!requirePassword(player, data)) {
            return;
        }
        if (player.isOp()) {
            remove(player, data.getUuid(), null);
        } else {
            dialog.askCurrent(player, data.getUuid(), password -> remove(player, data.getUuid(), password));
        }
    }

    /** Removes the password; null does it without a check. */
    private void remove(Player player, String uuid, String password) {
        provider.deletePwd(uuid, password).thenAccept(removed -> player.sendMessage(removed
                ? ChatColor.GREEN + "Backpack password removed."
                : ChatColor.RED + "The password could not be removed. Please try again."));
    }

    @Override
    public String getHelp() {
        return "- Remove the password of the held backpack";
    }

    @Override
    public String getPermission() {
        return PERMISSION;
    }
}
