package io.github.mcvalac.mcbackpack.bukkit.agents;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.tools.BackpackSummary;
import io.github.mcvalac.mcbackpack.tools.BackpackToolPort;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.util.ArrayList;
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
    private final BackpackKeys keys;
    private final PlatformScheduler scheduler;

    /**
     * Creates the port.
     *
     * @param plugin    The MCBackpack plugin.
     * @param provider  The backpack provider.
     * @param keys      The item keys.
     * @param scheduler The server's scheduler.
     */
    public BukkitBackpackToolPort(Plugin plugin, MCBackpackProvider provider, BackpackKeys keys,
                                  PlatformScheduler scheduler) {
        this.plugin = plugin;
        this.provider = provider;
        this.keys = keys;
        this.scheduler = scheduler;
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
        return provider.listByAccount(Account.player(playerUuid), limit)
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
        return onPlayerThread(player, () -> Optional.ofNullable(
                        BackpackKeys.text(player.getInventory().getItemInMainHand(), keys.uuid())))
                .thenCompose(uuid -> uuid.isEmpty()
                        ? CompletableFuture.completedFuture(Optional.<BackpackSummary>empty())
                        : provider.open(uuid.get())
                                .thenCompose(data -> data == null
                                        ? CompletableFuture.completedFuture(Optional.<BackpackSummary>empty())
                                        : onPlayerThread(player, () -> Optional.of(summarize(data)))));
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
        try {
            return InventorySerialization.fromBase64(base64);
        } catch (IOException e) {
            return new ItemStack[0];
        }
    }

    /**
     * Runs a read on the player's own thread.
     */
    private <T> CompletableFuture<T> onPlayerThread(Player player, Supplier<T> read) {
        CompletableFuture<T> result = new CompletableFuture<>();
        scheduler.runForEntity(player, () -> {
            try {
                result.complete(read.get());
            } catch (RuntimeException e) {
                result.completeExceptionally(e);
            }
        }, () -> result.completeExceptionally(new IllegalStateException("The player left.")));
        return result;
    }
}
