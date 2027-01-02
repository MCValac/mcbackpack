package io.github.mcvalac.mcbackpack.bukkit.command.util;

import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcvalac.mcbackpack.bukkit.command.IBackpackCommandHandle;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.item.CreationItems;
import io.github.mcvalac.mcbackpack.bukkit.item.ItemEdits;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.CompletableFuture;

/**
 * {@code /bp give}: gives an online player a new backpack. The console and the AI tool use it too.
 */
public class CHandleGiveBackpack implements IBackpackCommandHandle {

    private final Plugin plugin;
    private final BackpackKeys keys;
    private final PlatformScheduler scheduler;

    /**
     * @param plugin    The MCBackpack plugin.
     * @param keys      The item keys.
     * @param scheduler Reaches the thread that owns a player.
     */
    public CHandleGiveBackpack(Plugin plugin, BackpackKeys keys, PlatformScheduler scheduler) {
        this.plugin = plugin;
        this.keys = keys;
        this.scheduler = scheduler;
    }

    @Override
    public void invoke(CommandSender sender, String[] args) {
        int size = 27;
        try {
            size = args.length > 1 ? Integer.parseInt(args[1]) : size;
        } catch (NumberFormatException e) {
            size = 0;
        }
        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Usage: /bp give <player> [size]");
            return;
        }
        give(args[0], size).thenAccept(answer -> {
            String text = answer.startsWith("Error: ")
                    ? ChatColor.RED + answer.substring(7) : ChatColor.GREEN + answer;
            if (sender instanceof Player player) {
                scheduler.runForEntity(player, () -> player.sendMessage(text));
            } else {
                sender.sendMessage(text);
            }
        });
    }

    /**
     * Gives a backpack. Call it from any thread.
     * @param name The name of an online player.
     * @param size The number of slots.
     * @return The answer for whoever asked; a refusal starts with {@code Error:}.
     */
    public CompletableFuture<String> give(String name, int size) {
        Player target = plugin.getServer().getPlayerExact(name.trim());
        if (target == null) {
            return CompletableFuture.completedFuture("Error: Player " + name + " is not online.");
        }
        if (!CreationItems.isSize(size)) {
            return CompletableFuture.completedFuture("Error: Size must be a multiple of 9 between 9 and 54.");
        }
        CompletableFuture<String> answer = new CompletableFuture<>();
        scheduler.runForEntity(target, () -> {
            ItemEdits.giveOrDrop(target, CreationItems.create(keys, size, CreationItems.defaultTexture(plugin), ""));
            target.sendMessage(ChatColor.GREEN + "You received a backpack with " + size + " slots.");
            PluginLogs.of(plugin).record(LogDraft.audit("backpack.given").player(target.getUniqueId()).with("size", size));
            answer.complete("Gave " + target.getName() + " a backpack with " + size + " slots.");
        }, () -> answer.complete("Error: Player " + name + " left."));
        return answer;
    }

    @Override
    public String getHelp() {
        return "<player> [size] - Give a player a new backpack";
    }

    @Override
    public String getPermission() {
        return "mcbackpack.give";
    }
}
