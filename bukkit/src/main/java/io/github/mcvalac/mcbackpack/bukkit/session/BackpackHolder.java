package io.github.mcvalac.mcbackpack.bukkit.session;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Marks the inventory of an open backpack and names the backpack it shows.
 *
 * @param uuid The backpack's identifier.
 */
public record BackpackHolder(String uuid) implements InventoryHolder {

    /**
     * Builds the inventory of a backpack.
     *
     * @param uuid  The backpack's identifier.
     * @param size  Its number of slots.
     * @param items What it holds.
     * @return The inventory, ready to open.
     */
    static Inventory render(String uuid, int size, ItemStack[] items) {
        Inventory inventory = Bukkit.createInventory(new BackpackHolder(uuid), size, "Backpack");
        inventory.setContents(items);
        return inventory;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
