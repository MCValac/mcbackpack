package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.command.HeldBackpackCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.util.Replies;
import io.github.mcvalac.mcbackpack.bukkit.password.PasswordDialog;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.entity.Player;

/**
 * {@code /bp changepwd}: replaces the password of the held backpack.
 */
public class HandleChangePwd extends HeldBackpackCommand {

    static final String PERMISSION = "mcbackpack.changepwd";

    /**
     * Creates the subcommand.
     *
     * @param provider Where backpacks are stored.
     * @param dialog   Asks for passwords.
     * @param keys     The item keys.
     */
    public HandleChangePwd(MCBackpackProvider provider, PasswordDialog dialog, BackpackKeys keys) {
        super(provider, dialog, keys);
    }

    @Override
    protected void change(Player player, BackpackData data) {
        if (!requirePassword(player, data)) {
            return;
        }
        dialog.askCurrent(player, data.getUuid(), old ->
                dialog.ask(player, data.getUuid(), "Type the new password of this backpack in chat", password ->
                        Replies.send(player, provider.setPwd(data.getUuid(), password), "Backpack password changed.",
                                "The password could not be changed. Please try again.")));
    }

    @Override
    public String getHelp() {
        return "- Change the password of the held backpack";
    }

    @Override
    public String getPermission() {
        return PERMISSION;
    }
}
