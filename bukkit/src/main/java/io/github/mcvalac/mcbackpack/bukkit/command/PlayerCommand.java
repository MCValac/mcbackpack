package io.github.mcvalac.mcbackpack.bukkit.command;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * A subcommand only a player can run.
 */
public abstract class PlayerCommand implements IBackpackCommandHandle {

    @Override
    public final void invoke(CommandSender sender, String[] args) {
        if (sender instanceof Player player) {
            run(player, args);
        } else {
            sender.sendMessage(ChatColor.RED + "Only players can use this command.");
        }
    }

    /**
     * Runs the subcommand.
     *
     * @param player The player.
     * @param args   The arguments after the subcommand name.
     */
    protected abstract void run(Player player, String[] args);
}
