package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcengine.mclibs.bukkit.item.SkullTextures;
import io.github.mcvalac.mcbackpack.bukkit.command.PlayerCommand;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.item.ItemEdits;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Base64;

/**
 * {@code /bp texture}: gives a "Texture Applicator" head. Clicking a backpack with it puts
 * the texture on that backpack.
 */
public class CHandleChangeTexture extends PlayerCommand {

    private final BackpackKeys keys;

    /**
     * Creates the subcommand.
     *
     * @param keys The item keys.
     */
    public CHandleChangeTexture(BackpackKeys keys) {
        this.keys = keys;
    }

    @Override
    protected void run(Player player, String[] args) {
        if (args.length < 1) {
            player.sendMessage(ChatColor.RED + "/bp texture <base64_texture>");
            return;
        }
        String texture = args[0];
        try {
            Base64.getDecoder().decode(texture);
        } catch (IllegalArgumentException e) {
            player.sendMessage(ChatColor.RED + "Invalid texture value.");
            return;
        }

        ItemStack applicator = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) applicator.getItemMeta();
        SkullTextures.apply(meta, texture);
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "Backpack Texture Applicator");
        meta.getPersistentDataContainer().set(keys.textureApplicator(), PersistentDataType.STRING, texture);
        applicator.setItemMeta(meta);

        ItemEdits.giveOrDrop(player, applicator);
        player.sendMessage(ChatColor.GREEN + "Texture applicator received.");
    }

    @Override
    public String getHelp() {
        return "<base64_texture> - Get a backpack texture applicator";
    }

    @Override
    public String getPermission() {
        return "mcbackpack.texture";
    }
}
