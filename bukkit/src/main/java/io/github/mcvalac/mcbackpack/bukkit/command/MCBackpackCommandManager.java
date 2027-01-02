package io.github.mcvalac.mcbackpack.bukkit.command;

import io.github.mcvalac.mcbackpack.bukkit.password.PasswordDialog;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleChangeTexture;
import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleCreateBackpack;
import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleGiveBackpack;
import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleChangeModelData;
import io.github.mcvalac.mcbackpack.bukkit.command.util.HandleChangePwd;
import io.github.mcvalac.mcbackpack.bukkit.command.util.HandleDeletePwd;
import io.github.mcvalac.mcbackpack.bukkit.command.util.HandleHelp;
import io.github.mcvalac.mcbackpack.bukkit.command.util.HandleSetPwd;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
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
     * @param dialog   Asks for passwords.
     * @param keys     The item keys.
     * @param give     The subcommand that gives a player a backpack.
     */
    public MCBackpackCommandManager(Plugin plugin, MCBackpackProvider provider, PasswordDialog dialog,
                                    BackpackKeys keys, CHandleGiveBackpack give) {
        subcommands.put("create", new CHandleCreateBackpack(plugin, keys));
        subcommands.put("give", give);
        subcommands.put("texture", new CHandleChangeTexture(keys));
        subcommands.put("get", new CHandleChangeModelData(keys));
        subcommands.put("setpwd", new HandleSetPwd(provider, dialog, keys));
        subcommands.put("changepwd", new HandleChangePwd(provider, dialog, keys));
        subcommands.put("deletepwd", new HandleDeletePwd(provider, dialog, keys));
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
            sender.sendMessage(ChatColor.RED + "Unknown subcommand.");
            subcommands.get("help").invoke(sender, args);
            return true;
        }

        if (handle.getPermission() != null && !sender.hasPermission(handle.getPermission())) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }

        handle.invoke(sender, Arrays.copyOfRange(args, 1, args.length));
        return true;
    }

    /**
     * Returns the map of registered subcommands.
     *
     * @return The subcommands by name.
     */
    public Map<String, IBackpackCommandHandle> getSubcommands() {
        return subcommands;
    }
}
