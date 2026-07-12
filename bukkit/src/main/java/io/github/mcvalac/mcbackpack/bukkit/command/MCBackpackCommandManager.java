package io.github.mcvalac.mcbackpack.bukkit.command;

import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleChangeTexture;
import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleCreateBackpack;
import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleSet;
import io.github.mcvalac.mcbackpack.bukkit.command.util.HandleChangePwd;
import io.github.mcvalac.mcbackpack.bukkit.command.util.HandleDeletePwd;
import io.github.mcvalac.mcbackpack.bukkit.command.util.HandleHelp;
import io.github.mcvalac.mcbackpack.bukkit.command.util.HandleSetPwd;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manages all backpack subcommands and dispatches execution.
 */
public class MCBackpackCommandManager {

    private final Map<String, IBackpackCommandHandle> subcommands = new LinkedHashMap<>();

    /**
     * Constructs the command manager and registers all subcommands.
     *
     * @param plugin   The main plugin instance.
     * @param provider The backend provider instance.
     */
    public MCBackpackCommandManager(Plugin plugin, MCBackpackProvider provider) {
        subcommands.put("create", new CHandleCreateBackpack(plugin));
        subcommands.put("texture", new CHandleChangeTexture(plugin));
        subcommands.put("get", new CHandleSet(plugin));
        subcommands.put("setpwd", new HandleSetPwd(plugin, provider));
        subcommands.put("changepwd", new HandleChangePwd(plugin, provider));
        subcommands.put("deletepwd", new HandleDeletePwd(plugin, provider));
        subcommands.put("help", new HandleHelp(this));
    }

    /**
     * Dispatches the command to the appropriate subcommand handler.
     *
     * @param sender The command sender.
     * @param args   The full command arguments.
     * @return {@code true} if the command was handled.
     */
    public boolean dispatch(CommandSender sender, String[] args) {
        if (args.length == 0) {
            subcommands.get("help").invoke(sender, args);
            return true;
        }

        String sub = args[0].toLowerCase();
        IBackpackCommandHandle handle = subcommands.get(sub);

        if (handle == null) {
            String msg = ChatColor.RED + "Unknown subcommand.";
            sender.sendMessage(msg);
            subcommands.get("help").invoke(sender, args);
            return true;
        }

        // Permission check
        if (handle.getPermission() != null && !sender.hasPermission(handle.getPermission())) {
            String msg = ChatColor.RED + "You do not have permission to use this command.";
            sender.sendMessage(msg);
            return true;
        }

        // Strip the subcommand name from args
        String[] subArgs = (args.length > 1) ? Arrays.copyOfRange(args, 1, args.length) : new String[0];
        handle.invoke(sender, subArgs);
        return true;
    }

    /**
     * Returns the map of registered subcommands.
     *
     * @return An unmodifiable view of the subcommand map.
     */
    public Map<String, IBackpackCommandHandle> getSubcommands() {
        return subcommands;
    }
}
