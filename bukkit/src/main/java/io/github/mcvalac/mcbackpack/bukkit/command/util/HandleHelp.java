package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.bukkit.command.MCBackpackCommandManager;
import io.github.mcvalac.mcbackpack.bukkit.command.IBackpackCommandHandle;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.Map;

/**
 * Command handler that displays a help menu listing all available subcommands.
 */
public class HandleHelp implements IBackpackCommandHandle {

    /** The command manager used to retrieve the list of registered commands. */
    private final MCBackpackCommandManager manager;

    /**
     * Constructs the help command handler.
     *
     * @param manager The manager containing registered subcommands.
     */
    public HandleHelp(MCBackpackCommandManager manager) {
        this.manager = manager;
    }

    /**
     * Executes the help logic.
     * Generates a list of commands based on the player's permissions.
     *
     * @param sender The command sender.
     * @param args   Ignored.
     */
    @Override
    public void invoke(CommandSender sender, String[] args) {
        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "MCBackpack Commands");

        for (Map.Entry<String, IBackpackCommandHandle> entry : manager.getSubcommands().entrySet()) {
            String name = entry.getKey();
            IBackpackCommandHandle handle = entry.getValue();

            if (name.equalsIgnoreCase("help")) continue;

            if (handle.getPermission() == null || sender.hasPermission(handle.getPermission())) {
                sender.sendMessage(ChatColor.YELLOW + "/bp " + name + " " + ChatColor.GRAY + handle.getHelp());
            }
        }
        if (sender.hasPermission("mcbackpack.version")) {
            sender.sendMessage(ChatColor.YELLOW + "/bp version check " + ChatColor.GRAY + "- Check for a newer version");
        }
    }

    /**
     * Retrieves the help string for the help command.
     *
     * @return The usage syntax.
     */
    @Override
    public String getHelp() {
        return "- View this help menu";
    }

    /**
     * Retrieves the permission node for the help command.
     *
     * @return null, indicating no permission is required.
     */
    @Override
    public String getPermission() { return null; }
}
