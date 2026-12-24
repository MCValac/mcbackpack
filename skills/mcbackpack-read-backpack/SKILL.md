---
name: mcbackpack-read-backpack
description: Lets another plugin read what a MCBackpack backpack holds. Use it to inspect, count or check the items of a backpack without opening it.
metadata:
  tags: agents/skill plugin/mcbackpack
  updated: "2026-12-24"
---

# Read the Contents of a Backpack

Loads the stored record of a backpack and decodes its items.

## When to Use

- You count or check items in a backpack, such as for a quest or an admin tool.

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
       compileOnly 'io.github.mcvalac:mcbackpack-api:4.2.0'
       compileOnly 'io.github.mcvalac:mcbackpack-common:4.2.0'
       compileOnly 'io.github.mcvalac:mcbackpack-bukkit:4.2.0'
       compileOnly 'io.github.mcengine:plugin-libs-api:0.5.0'
       compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.5.0'
   }
   ```

   Never shade them into your jar.

## Steps

1. A backpack item carries its identifier as a text in its persistent data under `mcbackpack:backpack_uuid`. Read the record, then decode on the player's thread:

   ```java
   package com.example.myplugin;

   import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
   import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
   import io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization;
   import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
   import java.io.IOException;
   import org.bukkit.NamespacedKey;
   import org.bukkit.entity.Player;
   import org.bukkit.inventory.ItemStack;
   import org.bukkit.inventory.meta.ItemMeta;
   import org.bukkit.persistence.PersistentDataType;
   import org.bukkit.plugin.Plugin;

   public final class BackpackReader {

       private final Plugin plugin;

       private final PlatformScheduler scheduler;

       public BackpackReader(Plugin plugin) {
           this.plugin = plugin;
           this.scheduler = PlatformSchedulers.create(plugin);
       }

       /** Call on the player's thread. */
       public void countHeld(Player player) {
           MCBackpackProvider provider = backpacks();
           String uuid = heldUuid(player);
           if (provider == null || uuid == null) {
               return;
           }
           provider.open(uuid).thenAccept(data -> {
               if (data == null || data.isLocked()) {
                   return;
               }
               scheduler.runForEntity(player, () -> {
                   try {
                       int used = 0;
                       for (ItemStack item : InventorySerialization.fromBase64(data.getContent())) {
                           used += item == null ? 0 : 1;
                       }
                       player.sendMessage("Used slots: " + used + " of " + data.getSize());
                   } catch (IOException e) {
                       plugin.getLogger().warning("Unreadable backpack " + uuid);
                   }
               });
           });
       }

       /** The identifier on the item in the main hand, or null when it is no backpack. */
       private static String heldUuid(Player player) {
           ItemMeta meta = player.getInventory().getItemInMainHand().getItemMeta();
           return meta == null ? null : meta.getPersistentDataContainer()
                   .get(NamespacedKey.fromString("mcbackpack:backpack_uuid"), PersistentDataType.STRING);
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

`CompletableFuture<BackpackData> open(String uuid)` reads the record and opens no inventory. It holds null when there is no such backpack or the storage cannot be read. `getContent()` is a Base64 text, null or empty for an empty backpack; `InventorySerialization.fromBase64` turns it into an `ItemStack[]`.

## Threads and Failures

The future completes on a storage thread, not on a game thread. Go back to the player with `scheduler.runForEntity(player, task)` before you touch the player or an inventory; on Folia that is the player's own region. Sending a chat message is safe as shown. The stored contents are those of the last close: items moved in a backpack that is open right now are not in them. Respect `isLocked()`: a locked backpack is private.

## Without the Plugin

`backpacks()` gives null and the method does nothing, so your plugin keeps running. With `depend` the check is still harmless.

## Verification

1. Put three stacks in a backpack and close it.
2. Hold it and call `countHeld(player)`: it reports 3 used slots.
