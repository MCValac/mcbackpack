package io.github.mcvalac.mcbackpack.bukkit.listener.util;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.item.ItemEdits;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Objects;
import java.util.UUID;

/**
 * Turns a "Backpack Creation" item into a backpack when a player uses it: a new identifier,
 * a database record owned by the player, and one item of the stack stamped with it.
 */
public class LHandleCreateBackpack implements Listener {

    private final MCBackpackProvider provider;
    private final BackpackKeys keys;
    private final PlatformScheduler scheduler;

    /**
     * Creates the listener.
     *
     * @param provider  Where backpacks are stored.
     * @param keys      The item keys.
     * @param scheduler The server's scheduler.
     */
    public LHandleCreateBackpack(MCBackpackProvider provider, BackpackKeys keys, PlatformScheduler scheduler) {
        this.provider = provider;
        this.keys = keys;
        this.scheduler = scheduler;
    }

    /**
     * Creates the record. Runs with LOW priority so it handles a creation item before the
     * listener that opens backpacks sees the click.
     *
     * @param event The interaction.
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        Integer size = keys.sizeOf(item);
        if (size == null || BackpackKeys.text(item, keys.uuid()) != null) {
            return;
        }
        // Keeps the head from being placed as a block.
        event.setCancelled(true);

        Player player = event.getPlayer();
        if (item.getAmount() > 1 && player.getInventory().firstEmpty() == -1) {
            player.sendMessage(ChatColor.RED + "Your inventory is full.");
            return;
        }

        String uuid = UUID.randomUUID().toString();
        String texture = Objects.requireNonNullElse(BackpackKeys.text(item, keys.texture()), "");
        EquipmentSlot hand = event.getHand();
        provider.create(uuid, texture, size, Account.player(player.getUniqueId())).whenComplete((created, error) -> {
            if (error == null) {
                scheduler.runForEntity(player, () -> stamp(player, hand, uuid, size));
            } else {
                player.sendMessage(ChatColor.RED + "Could not create the backpack. Your item was not used, please try again.");
            }
        });
    }

    /** Turns one item of the held stack into the backpack. */
    private void stamp(Player player, EquipmentSlot hand, String uuid, int size) {
        ItemStack held = player.getInventory().getItem(hand);
        // A second click may have been first: never give a finished backpack a new identifier.
        if (!Objects.equals(keys.sizeOf(held), size) || BackpackKeys.text(held, keys.uuid()) != null) {
            player.sendMessage(ChatColor.RED + "Backpack item moved before initialization completed.");
            return;
        }

        ItemStack backpack = held.clone();
        backpack.setAmount(1);
        ItemMeta meta = backpack.getItemMeta();
        meta.getPersistentDataContainer().set(keys.uuid(), PersistentDataType.STRING, uuid);
        meta.setDisplayName(ChatColor.GOLD + "Backpack " + size);
        backpack.setItemMeta(meta);

        if (held.getAmount() > 1) {
            held.setAmount(held.getAmount() - 1);
            ItemEdits.giveOrDrop(player, backpack);
        } else {
            player.getInventory().setItem(hand, backpack);
        }
        player.sendMessage(ChatColor.GREEN + "Backpack initialized successfully.");
    }
}
