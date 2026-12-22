package io.github.mcvalac.mcbackpack.bukkit.util;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.io.IOException;

/**
 * Marks the inventory of an open backpack and names the backpack it shows.
 */
public final class BackpackHolder implements InventoryHolder {

    private final String uuid;

    private BackpackHolder(String uuid) {
        this.uuid = uuid;
    }

    /**
     * Builds the inventory of a backpack.
     *
     * @param data The backpack as stored.
     * @return The inventory, ready to open.
     * @throws IOException If the stored contents cannot be read.
     */
    public static Inventory render(BackpackData data) throws IOException {
        Inventory inventory = Bukkit.createInventory(new BackpackHolder(data.getUuid()), data.getSize(), "Backpack");
        inventory.setContents(InventorySerialization.fromBase64(data.getContent()));
        return inventory;
    }

    /** {@return the backpack's identifier} */
    public String getUuid() {
        return uuid;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
