package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.session.BackpackHolder;
import org.bukkit.ChatColor;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Keeps backpacks, also inside a bundle or shulker box, out of an open backpack, and in the
 * player's inventory while one is open.
 */
public class HandleInventoryRestrict implements Listener {

    private final BackpackKeys keys;

    /**
     * Creates the listener.
     *
     * @param keys The item keys.
     */
    public HandleInventoryRestrict(BackpackKeys keys) {
        this.keys = keys;
    }

    /**
     * Stops a backpack from being dragged over the open backpack.
     *
     * @param event The drag.
     */
    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        int topSize = event.getView().getTopInventory().getSize();
        if (event.getView().getTopInventory().getHolder() instanceof BackpackHolder
                && keys.containsBackpack(event.getOldCursor())
                && event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) {
            refuse(event, event.getWhoClicked());
        }
    }

    /**
     * Stops a backpack from being clicked into the open backpack, or dropped.
     *
     * @param event The click.
     */
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof BackpackHolder)) {
            return;
        }
        InventoryAction action = event.getAction();
        boolean dropsSlot = action == InventoryAction.DROP_ALL_SLOT || action == InventoryAction.DROP_ONE_SLOT;
        boolean dropsCursor = action == InventoryAction.DROP_ALL_CURSOR || action == InventoryAction.DROP_ONE_CURSOR;
        if (dropsSlot && isBackpack(event.getCurrentItem()) || dropsCursor && isBackpack(event.getCursor())) {
            event.setCancelled(true);
            return;
        }

        boolean onTop = event.getClickedInventory() == event.getView().getTopInventory();
        boolean placed = onTop && (keys.containsBackpack(event.getCursor())
                || event.getClick() == ClickType.NUMBER_KEY
                && keys.containsBackpack(event.getWhoClicked().getInventory().getItem(event.getHotbarButton()))
                || event.getClick() == ClickType.SWAP_OFFHAND
                && keys.containsBackpack(event.getWhoClicked().getInventory().getItemInOffHand()));
        boolean shifted = !onTop && action == InventoryAction.MOVE_TO_OTHER_INVENTORY
                && keys.containsBackpack(event.getCurrentItem());
        if (placed || shifted) {
            refuse(event, event.getWhoClicked());
        }
    }

    private static void refuse(Cancellable event, HumanEntity player) {
        event.setCancelled(true);
        player.sendMessage(ChatColor.RED + "You cannot put a backpack inside another backpack.");
    }

    private boolean isBackpack(ItemStack item) {
        return keys.sizeOf(item) != null;
    }
}
