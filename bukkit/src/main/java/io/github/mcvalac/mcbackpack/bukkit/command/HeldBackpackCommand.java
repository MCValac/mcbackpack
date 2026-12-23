package io.github.mcvalac.mcbackpack.bukkit.command;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/**
 * A subcommand that changes the password of the backpack in the player's main hand.
 */
public abstract class HeldBackpackCommand extends PlayerCommand {

    /** Where backpacks are stored. */
    protected final MCBackpackProvider provider;

    private final BackpackKeys keys;

    /**
     * Creates the subcommand.
     *
     * @param provider Where backpacks are stored.
     * @param keys     The item keys.
     */
    protected HeldBackpackCommand(MCBackpackProvider provider, BackpackKeys keys) {
        this.provider = provider;
        this.keys = keys;
    }

    @Override
    protected final void run(Player player, String[] args) {
        if (args.length < requiredArguments(player)) {
            player.sendMessage(ChatColor.RED + usage());
            return;
        }
        String uuid = BackpackKeys.text(player.getInventory().getItemInMainHand(), keys.uuid());
        if (uuid == null) {
            player.sendMessage(ChatColor.RED + "You must hold a backpack in your main hand.");
            return;
        }
        provider.open(uuid).thenAccept(data -> {
            if (data == null) {
                player.sendMessage(ChatColor.RED + "Backpack not found.");
            } else {
                change(player, args, data);
            }
        });
    }

    /**
     * Tells how many arguments a player has to give.
     *
     * @param player The player.
     * @return The number of arguments.
     */
    protected abstract int requiredArguments(Player player);

    /** {@return the full command, shown when arguments are missing} */
    protected abstract String usage();

    /**
     * Changes the held backpack. Runs off the game threads.
     *
     * @param player The player.
     * @param args   The arguments.
     * @param data   The held backpack as stored.
     */
    protected abstract void change(Player player, String[] args, BackpackData data);

    /**
     * Checks that a backpack has a password, and tells the player when it has none.
     *
     * @param player The player.
     * @param data   The backpack.
     * @return True when it has one.
     */
    protected static boolean requirePassword(Player player, BackpackData data) {
        if (!data.isLocked()) {
            player.sendMessage(ChatColor.YELLOW + "Backpack doesn't have a password yet.");
        }
        return data.isLocked();
    }

    @Override
    public String getPermission() {
        return null;
    }
}
