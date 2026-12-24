---
name: mcbackpack-fill-backpack
description: Lets another plugin make a MCBackpack backpack with items already in it, or replace the stored items of one that nobody has open. Use it for loot, kits or moving items into backpacks.
metadata:
  tags: agents/skill plugin/mcbackpack
  updated: "2026-12-24"
---

# Fill a Backpack with Items

Writes the items of a backpack that nobody can have open yet.

## When to Use

- You hand out a backpack that already holds a kit or loot.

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
       compileOnly 'io.github.mcvalac:mcbackpack-bukkit:4.1.0'
       compileOnly 'io.github.mcengine:plugin-libs-api:0.5.0'
       compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.5.0'
   }
   ```

   Never shade them into your jar.

## Steps

1. Fill a backpack before anyone has its item. A backpack that is open writes its own contents on close, over yours, and items you took from it would then exist twice. No function tells whether a backpack is open.

2. Create, then save, then hand out the item:

   ```java
   package com.example.myplugin;

   import io.github.mcengine.mclibs.api.account.Account;
   import io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization;
   import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
   import java.io.IOException;
   import java.util.UUID;
   import java.util.function.Consumer;
   import org.bukkit.inventory.ItemStack;
   import org.bukkit.plugin.Plugin;

   public final class KitBackpack {

       private final Plugin plugin;

       public KitBackpack(Plugin plugin) {
           this.plugin = plugin;
       }

       /**
        * Call on the thread that owns the items. ready gets the identifier of the filled backpack
        * on a storage thread; build and give the item from there.
        */
       public void create(UUID owner, ItemStack[] kit, Consumer<String> ready) throws IOException {
           MCBackpackProvider provider = backpacks();
           if (provider == null) {
               return;
           }
           String uuid = UUID.randomUUID().toString();
           String content = InventorySerialization.toBase64(kit);
           provider.create(uuid, "", 27, Account.player(owner))
                   .thenCompose(done -> provider.save(uuid, content))
                   .whenComplete((done, error) -> {
                       if (error == null) {
                           ready.accept(uuid);
                       } else {
                           plugin.getLogger().warning("Backpack " + uuid + " could not be filled: " + error);
                       }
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

3. The item is a `PLAYER_HEAD` with the identifier as a text in its persistent data under `mcbackpack:backpack_uuid`. Give it on the player's thread.

## The Functions

- `CompletableFuture<Void> create(String uuid, String texture, int size, Account owner)`, with a size of 9 to 54 in steps of 9.
- `CompletableFuture<Void> save(String uuid, String contentBase64)` replaces all stored contents. Make the text with `InventorySerialization.toBase64(ItemStack[])`; the array is at most as long as the size.

## Threads and Failures

Futures complete on a storage thread. Both fail when nothing was stored, `save` also when no such backpack exists. Do not take items from a player before `save` has succeeded.

## Without the Plugin

`backpacks()` gives null and the method does nothing, so your plugin keeps running. With `depend` the check is still harmless.

## Verification

1. Call `create` with a kit of two stacks and give the item with the identifier `ready` receives.
2. Open it: both stacks are there.
