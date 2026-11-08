package io.github.mcvalac.mcbackpack.bukkit.agents;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.Schedulers;
import io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcvalac.mcbackpack.common.account.PlayerAccounts;
import io.github.mcvalac.mcbackpack.tools.BackpackSummary;
import io.github.mcvalac.mcbackpack.tools.BackpackToolPort;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * The server side of the AI tools. Item stacks are only read and decoded on the player's
 * own thread (the main thread on Spigot and Paper, the entity's region on Folia), and the
 * database is only reached through the asynchronous provider.
 */
public final class BukkitBackpackToolPort implements BackpackToolPort {

    /** The most item lines one backpack is described with. */
    static final int MAX_ITEM_LINES = 30;

    private final Plugin plugin;
    private final MCBackpackProvider provider;
    private final PlayerAccounts accounts;
    private final NamespacedKey uuidKey;

    /**
     * Creates the port.
     *
     * @param plugin   The MCBackpack plugin.
     * @param provider The backpack provider.
     * @param accounts The resolver for a player's account.
     */
    public BukkitBackpackToolPort(Plugin plugin, MCBackpackProvider provider, PlayerAccounts accounts) {
        this.plugin = plugin;
        this.provider = provider;
        this.accounts = accounts;
        this.uuidKey = new NamespacedKey(plugin, "backpack_uuid");
    }

    @Override
    public CompletableFuture<Boolean> isOnlinePlayer(UUID playerUuid) {
        return CompletableFuture.completedFuture(plugin.getServer().getPlayer(playerUuid) != null);
    }

    @Override
    public CompletableFuture<List<BackpackSummary>> ownedBackpacks(UUID playerUuid, int limit) {
        Player player = plugin.getServer().getPlayer(playerUuid);
        if (player == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        return accounts.of(playerUuid)
                .thenCompose(account -> provider.listByAccount(account, limit))
                .thenCompose(backpacks -> onPlayerThread(player, () -> {
                    List<BackpackSummary> summaries = new ArrayList<>(backpacks.size());
                    for (BackpackData backpack : backpacks) {
                        summaries.add(summarize(backpack));
                    }
                    return summaries;
                }));
    }

    @Override
    public CompletableFuture<Optional<BackpackSummary>> heldBackpack(UUID playerUuid) {
        Player player = plugin.getServer().getPlayer(playerUuid);
        if (player == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return onPlayerThread(player, () -> heldBackpackUuid(player))
                .thenCompose(uuid -> uuid.isEmpty()
                        ? CompletableFuture.completedFuture(Optional.<BackpackSummary>empty())
                        : provider.open(uuid.get(), playerUuid.toString())
                                .thenCompose(data -> data == null
                                        ? CompletableFuture.completedFuture(Optional.<BackpackSummary>empty())
                                        : onPlayerThread(player, () -> Optional.of(summarize(data)))));
    }

    /**
     * Reads the identifier of the initialized backpack in the player's main hand.
     */
    private Optional<String> heldBackpackUuid(Player player) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() != Material.PLAYER_HEAD) {
            return Optional.empty();
        }
        ItemMeta meta = hand.getItemMeta();
        if (meta == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(meta.getPersistentDataContainer().get(uuidKey, PersistentDataType.STRING));
    }

    /**
     * Summarizes a backpack, decoding its contents unless it is locked.
     */
    private static BackpackSummary summarize(BackpackData data) {
        if (data.isLocked()) {
            return BackpackSummary.locked(data.getUuid(), data.getSize());
        }
        ItemStack[] items = decode(data.getContent());
        Map<String, Integer> counts = new LinkedHashMap<>();
        int used = 0;
        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) {
                continue;
            }
            used++;
            counts.merge(item.getType().getKey().getKey(), item.getAmount(), Integer::sum);
        }
        List<String> lines = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(MAX_ITEM_LINES)
                .map(e -> e.getValue() + " x " + e.getKey())
                .toList();
        return new BackpackSummary(data.getUuid(), data.getSize(), false, used, lines);
    }

    private static ItemStack[] decode(String base64) {
        if (base64 == null || base64.isEmpty()) {
            return new ItemStack[0];
        }
        try {
            return InventorySerialization.fromBytes(Base64.getDecoder().decode(base64));
        } catch (IOException | IllegalArgumentException e) {
            return new ItemStack[0];
        }
    }

    /**
     * Runs a read on the player's own thread.
     */
    private static <T> CompletableFuture<T> onPlayerThread(Player player, Supplier<T> read) {
        CompletableFuture<T> result = new CompletableFuture<>();
        Schedulers.runForEntity(player, () -> {
            try {
                result.complete(read.get());
            } catch (RuntimeException e) {
                result.completeExceptionally(e);
            }
        }, () -> result.completeExceptionally(new IllegalStateException("The player left.")));
        return result;
    }
}
