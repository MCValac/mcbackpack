---
name: mcbackpack-create-backpack
description: Lets another plugin make a new MCBackpack backpack and give its item to a player. Use it for rewards, shops or kits that hand out backpacks.
metadata:
  tags: agents/skill plugin/mcbackpack
  updated: "2026-12-24"
---

# Give a Player a New Backpack

Stores a new backpack that the player owns, then gives the item that opens it.

## When to Use

- Your plugin sells, rewards or hands out backpacks.

## Prerequisites

- MCBackpack 4.0.0 or newer and its required plugin MCLibs 0.5.0 or newer on the server, with `enable: true` in `plugins/MCBackpack/config.yml`.
- Java 25.
- The `plugin.yml` of your plugin has `softdepend: [MCBackpack]`, or `depend: [MCBackpack]` when your plugin is useless without it.
- Your `build.gradle` has these libraries. The credentials are a GitHub user name and a token with `read:packages` in `GITHUB_ACTOR` and `GITHUB_TOKEN`:

   ```groovy
   repositories {
       mavenCentral()
       maven { url = 'https://hub.spigotmc.org/nexus/content/repositories/snapshots/' }
       ['MCValac/mcbackpack', 'MCEngine/plugin-libs'].each { repo ->
           maven {
               url = "https://maven.pkg.github.com/${repo}"
               credentials {
                   username = System.getenv('GITHUB_ACTOR')
                   password = System.getenv('GITHUB_TOKEN')
               }
           }
       }
   }

   dependencies {
       compileOnly 'org.spigotmc:spigot-api:26.4-R0.1-SNAPSHOT'
       compileOnly 'io.github.mcvalac:mcbackpack-api:4.1.0'
       compileOnly 'io.github.mcvalac:mcbackpack-common:4.1.0'
       compileOnly 'io.github.mcengine:plugin-libs-api:0.5.0'
       compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.5.0'
   }
   ```

   Never shade them into your jar.

## Steps

1. A backpack item carries its identifier as a text in its persistent data under `mcbackpack:backpack_uuid`. A player head with that key opens the backpack on right click. Store the record first, and give the item only when that worked:

   ```java
   package com.example.myplugin;

   import io.github.mcengine.mclibs.api.account.Account;
   import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
   import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
   import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
   import java.util.UUID;
   import org.bukkit.ChatColor;
   import org.bukkit.Material;
   import org.bukkit.NamespacedKey;
   import org.bukkit.entity.Player;
   import org.bukkit.inventory.ItemStack;
   import org.bukkit.inventory.meta.ItemMeta;
   import org.bukkit.persistence.PersistentDataType;
   import org.bukkit.plugin.Plugin;

   public final class BackpackReward {

       private final Plugin plugin;

       private final PlatformScheduler scheduler;

       public BackpackReward(Plugin plugin) {
           this.plugin = plugin;
           this.scheduler = PlatformSchedulers.create(plugin);
       }

       /** Call on the player's thread. The size is 9, 18, 27, 36, 45 or 54. */
       public void give(Player player, int size) {
           MCBackpackProvider provider = backpacks();
           if (provider == null) {
               return;
           }
           String uuid = UUID.randomUUID().toString();
           provider.create(uuid, "", size, Account.player(player.getUniqueId())).whenComplete((done, error) -> {
               if (error != null) {
                   player.sendMessage(ChatColor.RED + "Your backpack could not be created.");
                   return;
               }
               scheduler.runForEntity(player, () -> {
                   ItemStack item = new ItemStack(Material.PLAYER_HEAD);
                   ItemMeta meta = item.getItemMeta();
                   meta.getPersistentDataContainer().set(
                           NamespacedKey.fromString("mcbackpack:backpack_uuid"), PersistentDataType.STRING, uuid);
                   meta.setDisplayName(ChatColor.GOLD + "Backpack " + size);
                   item.setItemMeta(meta);
                   player.getInventory().addItem(item).values()
                           .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
               });
           });
       }

       private MCBackpackProvider backpacks() {
           // Asked first, so that no MCBackpack class is loaded on a server without it.
           if (!plugin.getServer().getPluginManager().isPluginEnabled("MCBackpack")) {
               return null;
           }
           return plugin.getServer().getServicesManager().load(MCBackpackProvider.class);
       }
   }
   ```

## The Functions

`CompletableFuture<Void> create(String uuid, String texture, int size, Account owner)`. `texture` is a Base64 head texture kept with the record, empty for none; it does not change the item you build. `owner` is `Account.player(uuid)`, or null for a backpack that the first account that opens it claims.

## Threads and Failures

The future completes on a storage thread, not on a game thread. Go back to the player with `scheduler.runForEntity(player, task)` before you touch the player or an inventory; on Folia that is the player's own region. Sending a chat message is safe as shown. The future fails when the record was not stored: give no item then. If the player leaves before the item is given, the record stays without an item.

## Without the Plugin

`backpacks()` gives null and the method does nothing, so your plugin keeps running. With `depend` the check is still harmless.

## Verification

1. Call `give(player, 27)`. The player gets a head named `Backpack 27`.
2. Right click it, put items in, close it, open it again: the items are there.
