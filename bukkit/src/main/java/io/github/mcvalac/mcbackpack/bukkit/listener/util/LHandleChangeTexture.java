package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcengine.mclibs.bukkit.item.SkullTextures;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.item.ItemEdits;
import io.github.mcvalac.mcbackpack.bukkit.util.Replies;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * Applies a texture when a player clicks a backpack with a texture applicator, on the item
 * and in the database.
 */
public class LHandleChangeTexture implements Listener {

    private final MCBackpackProvider provider;
    private final BackpackKeys keys;

    /**
     * Creates the listener.
     *
     * @param provider Where backpacks are stored.
     * @param keys     The item keys.
     */
    public LHandleChangeTexture(MCBackpackProvider provider, BackpackKeys keys) {
        this.provider = provider;
        this.keys = keys;
    }

    /**
     * Applies the texture and uses up one applicator.
     *
     * @param event The click.
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String texture = BackpackKeys.text(event.getCursor(), keys.textureApplicator());
        ItemStack backpack = event.getCurrentItem();
        String uuid = BackpackKeys.text(backpack, keys.uuid());
        if (texture == null || uuid == null || !(backpack.getItemMeta() instanceof SkullMeta meta)) {
            return;
        }
        event.setCancelled(true);

        SkullTextures.apply(meta, texture);
        meta.getPersistentDataContainer().set(keys.texture(), PersistentDataType.STRING, texture);
        backpack.setItemMeta(meta);
        ItemEdits.takeOneFromCursor(event);

        Player player = (Player) event.getWhoClicked();
        Replies.send(player, provider.setTexture(uuid, texture),
                "Backpack texture applied.", "The texture is on the item, but it could not be stored.");
        player.updateInventory();
    }
}
