package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.bukkit.command.PlayerCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.item.CreationItems;
import io.github.mcvalac.mcbackpack.bukkit.item.ItemEdits;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * {@code /bp create}: gives a "Backpack Creation" head that holds a size and a texture. It
 * becomes a backpack with its own identifier when the player first uses it.
 */
public class CHandleCreateBackpack extends PlayerCommand {

    private final Plugin plugin;
    private final BackpackKeys keys;

    /**
     * Creates the subcommand.
     *
     * @param plugin The plugin, for its configuration.
     * @param keys   The item keys.
     */
    public CHandleCreateBackpack(Plugin plugin, BackpackKeys keys) {
        this.plugin = plugin;
        this.keys = keys;
    }

    @Override
    protected void run(Player player, String[] args) {
        int size = 27;
        if (args.length > 0) {
            try {
                size = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "Invalid number format.");
                return;
            }
            if (!CreationItems.isSize(size)) {
                player.sendMessage(ChatColor.RED + "Size must be a multiple of 9 between 9 and 54.");
                return;
            }
        }
        String texture = args.length > 1 ? args[1] : CreationItems.defaultTexture(plugin);
        ItemStack item = CreationItems.create(keys, size, texture, args.length > 2 ? args[2] : "");

        ItemEdits.giveOrDrop(player, item);
        player.sendMessage(ChatColor.GREEN + "Backpack creation item received.");
    }

    @Override
    public String getHelp() {
        return "[size] [texture] - Get a new backpack item";
    }

    @Override
    public String getPermission() {
        return "mcbackpack.create";
    }
}
