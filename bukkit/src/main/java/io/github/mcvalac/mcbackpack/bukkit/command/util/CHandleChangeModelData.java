package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcvalac.mcbackpack.bukkit.command.PlayerCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.item.ItemEdits;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;

/**
 * {@code /bp get model data}: gives a "Model Data Applicator" item.
 */
public class CHandleChangeModelData extends PlayerCommand {

    private final BackpackKeys keys;

    /**
     * Creates the subcommand.
     *
     * @param keys The item keys.
     */
    public CHandleChangeModelData(BackpackKeys keys) {
        this.keys = keys;
    }

    @Override
    protected void run(Player player, String[] args) {
        if (args.length < 3 || !args[0].equalsIgnoreCase("model") || !args[1].equalsIgnoreCase("data")) {
            player.sendMessage(ChatColor.RED + "/bp get model data <model_data>");
            return;
        }
        String modelData = String.join(" ", Arrays.copyOfRange(args, 2, args.length));

        ItemStack applicator = new ItemStack(Material.PAPER);
        ItemMeta meta = applicator.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "Backpack Model Data Applicator");
        meta.getPersistentDataContainer().set(keys.modelDataApplicator(), PersistentDataType.STRING, modelData);
        applicator.setItemMeta(meta);

        ItemEdits.giveOrDrop(player, applicator);
        player.sendMessage(ChatColor.GREEN + "Model data applicator received.");
    }

    @Override
    public String getHelp() {
        return "model data <model_data> - Get set subcommands";
    }

    @Override
    public String getPermission() {
        return "mcbackpack.get";
    }
}
