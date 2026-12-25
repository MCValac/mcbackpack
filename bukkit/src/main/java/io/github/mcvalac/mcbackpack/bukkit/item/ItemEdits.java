package io.github.mcvalac.mcbackpack.bukkit.item;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collection;
import java.util.List;

/**
 * The item changes several commands and listeners share.
 */
public final class ItemEdits {

    private ItemEdits() {
    }

    /**
     * Gives a backpack a custom model, and records it on the item.
     *
     * @param meta      The backpack's meta.
     * @param keys      The item keys.
     * @param modelData The model data string.
     */
    public static void setModelData(ItemMeta meta, BackpackKeys keys, String modelData) {
        meta.getPersistentDataContainer().set(keys.modelData(), PersistentDataType.STRING, modelData);
        CustomModelDataComponent component = meta.getCustomModelDataComponent();
        component.setStrings(List.of(modelData));
        meta.setCustomModelDataComponent(component);
    }

    /**
     * Takes one item off the cursor of a click.
     *
     * @param event The click.
     */
    public static void takeOneFromCursor(InventoryClickEvent event) {
        ItemStack cursor = event.getCursor();
        if (cursor.getAmount() > 1) {
            cursor.setAmount(cursor.getAmount() - 1);
            event.getView().setCursor(cursor);
        } else {
            event.getView().setCursor(null);
        }
    }

    /**
     * Puts an item in a player's inventory, or at their feet when it is full or the player is dead: the
     * inventory of a dead player is emptied.
     *
     * @param player The player.
     * @param item   The item.
     */
    public static void giveOrDrop(Player player, ItemStack item) {
        Collection<ItemStack> left = player.isDead() ? List.of(item) : player.getInventory().addItem(item).values();
        left.forEach(rest -> player.getWorld().dropItemNaturally(player.getLocation(), rest));
    }
}
