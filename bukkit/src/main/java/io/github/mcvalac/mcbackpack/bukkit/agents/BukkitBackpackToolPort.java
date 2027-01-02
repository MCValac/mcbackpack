package io.github.mcvalac.mcbackpack.bukkit.agents;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.bukkit.item.SkullTextures;
import io.github.mcengine.mclibs.bukkit.item.StoredItems;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleGiveBackpack;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcvalac.mcbackpack.tools.BackpackSummary;
import io.github.mcvalac.mcbackpack.tools.BackpackToolPort;
import io.github.mcvalac.mcbackpack.tools.BackpackTools;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.Base64;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The server side of the AI tools. The player's inventory is only read on the player's
 * own thread (the main thread on Spigot and Paper, the entity's region on Folia). Stored
 * contents are read and decoded off the game threads.
 */
public final class BukkitBackpackToolPort implements BackpackToolPort {

    /** The most item lines one backpack is described with. */
    static final int MAX_ITEM_LINES = 30;

    /** The most backpacks of one player an operator reads at once. */
    private static final int MAX_LISTED = 20;

    private final Plugin plugin;
    private final MCBackpackProvider provider;
    private final BackpackKeys keys;
    private final PlatformScheduler scheduler;
    private final CHandleGiveBackpack give;

    /**
     * Creates the port.
     *
     * @param plugin    The MCBackpack plugin.
     * @param provider  The backpack provider.
     * @param keys      The item keys.
     * @param scheduler The server's scheduler.
     * @param give      Gives a player a backpack.
     */
    public BukkitBackpackToolPort(Plugin plugin, MCBackpackProvider provider, BackpackKeys keys,
                                  PlatformScheduler scheduler, CHandleGiveBackpack give) {
        this.give = give;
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
    public CompletableFuture<String> give(String playerName, int size) {
        return give.give(playerName, size);
    }

    @Override
    public CompletableFuture<List<BackpackSummary>> ownedBackpacks(UUID playerUuid, int limit) {
        Player player = plugin.getServer().getPlayer(playerUuid);
        if (player == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        return provider.listByAccount(Account.player(playerUuid), limit)
                .thenCompose(backpacks -> onPlayerThread(player, () -> carried(player))
                        .thenApplyAsync(carried -> backpacks.stream()
                                .map(backpack -> carried.contains(backpack.getUuid())
                                        ? summarize(backpack)
                                        : BackpackSummary.notCarried(backpack.getUuid(), backpack.getSize(),
                                                backpack.isLocked()))
                                .toList()));
    }

    /**
     * Writes the backpacks of any player for an operator, also of an offline one.
     *
     * @param player The player.
     * @return A future with the text.
     */
    public CompletableFuture<String> describe(UUID player) {
        // Off the thread that answered: reading many items takes a while.
        return provider.listByAccount(Account.player(player), MAX_LISTED).thenApplyAsync(backpacks -> backpacks.isEmpty()
                ? "Owns no backpacks." : backpacks.stream()
                        .map(backpack -> "- " + BackpackTools.describe(summarize(backpack))).collect(Collectors.joining("\n")));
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
                        : provider.open(uuid.get()).thenApplyAsync(data ->
                                Optional.ofNullable(data).map(BukkitBackpackToolPort::summarize)));
    }

    @Override
    public CompletableFuture<String> editHeld(UUID playerUuid, String texture, String name) {
        if (!texture.isEmpty() && !isBase64(texture)) {
            return CompletableFuture.completedFuture("Error: The texture is not Base64.");
        }
        return withHeld(playerUuid, (player, uuid) ->
                (texture.isEmpty() ? CompletableFuture.<Void>completedFuture(null) : provider.setTexture(uuid, texture))
                        .thenCompose(stored -> onPlayerThread(player, () -> change(player, uuid, texture, name))));
    }

    /** The player may have put the backpack away while its texture was stored. */
    private String change(Player player, String uuid, String texture, String name) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!uuid.equals(BackpackKeys.text(item, keys.uuid())) || !(item.getItemMeta() instanceof SkullMeta meta)) {
            return "Error: The backpack is no longer in the hand of the player.";
        }
        if (!texture.isEmpty()) {
            SkullTextures.apply(meta, texture);
            meta.getPersistentDataContainer().set(keys.texture(), PersistentDataType.STRING, texture);
        }
        if (!name.isEmpty()) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
        }
        item.setItemMeta(meta);
        return "The backpack was changed.";
    }

    private static boolean isBase64(String texture) {
        try {
            Base64.getDecoder().decode(texture);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    @Override
    public CompletableFuture<String> deleteHeld(UUID playerUuid, boolean withItems) {
        return withHeld(playerUuid, (player, uuid) ->
                provider.delete(uuid, data -> withItems || !data.isLocked() && summarize(data).usedSlots() == 0)
                        .thenCompose(deleted -> deleted
                                ? onPlayerThread(player, () -> takeAway(player, uuid))
                                : CompletableFuture.completedFuture("Error: The backpack holds items or has a password. "
                                        + "Empty it first, or ask the caller whether everything in it may be destroyed.")));
    }

    private String takeAway(Player player, String uuid) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (uuid.equals(BackpackKeys.text(item, keys.uuid()))) {
                item.setAmount(0);
            }
        }
        return "The backpack was deleted.";
    }

    private CompletableFuture<String> withHeld(UUID playerUuid,
                                               BiFunction<Player, String, CompletableFuture<String>> change) {
        Player player = plugin.getServer().getPlayer(playerUuid);
        if (player == null) {
            return CompletableFuture.completedFuture("Error: The player is not online.");
        }
        return onPlayerThread(player, () -> Optional.ofNullable(
                        BackpackKeys.text(player.getInventory().getItemInMainHand(), keys.uuid())))
                .thenCompose(uuid -> uuid.isEmpty()
                        ? CompletableFuture.completedFuture("Error: The caller holds no backpack in the main hand.")
                        : change.apply(player, uuid.get()));
    }

    /** The backpacks a player has with them. The owner stays recorded after a sale, so it proves nothing. */
    private Set<String> carried(Player player) {
        Set<String> found = new HashSet<>();
        for (ItemStack item : player.getInventory().getContents()) {
            String uuid = BackpackKeys.text(item, keys.uuid());
            if (uuid != null) {
                found.add(uuid);
            }
        }
        return found;
    }

    /**
     * Summarizes a backpack, decoding its contents unless it is locked.
     */
    private static BackpackSummary summarize(BackpackData data) {
        if (data.isLocked()) {
            return BackpackSummary.locked(data.getUuid(), data.getSize());
        }
        ItemStack[] items = StoredItems.decode(data.getContent(), data.getSize());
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
