---
name: mcbackpack-list-backpacks
description: Lets another plugin list the MCBackpack backpacks that an account owns. Use it for a menu, a command or a limit on how many backpacks a player may have.
metadata:
  tags: agents/skill plugin/mcbackpack
  updated: "2026-12-24"
---

# List the Backpacks of an Account

Reads which backpacks an account owns, oldest first.

## When to Use

- You show a player their backpacks.
- You limit how many backpacks a player may get.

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

1. Ask with the account of the player:

   ```java
   package com.example.myplugin;

   import io.github.mcengine.mclibs.api.account.Account;
   import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
   import org.bukkit.entity.Player;
   import org.bukkit.plugin.Plugin;

   public final class BackpackList {

       private final Plugin plugin;

       public BackpackList(Plugin plugin) {
           this.plugin = plugin;
       }

       public void show(Player player) {
           MCBackpackProvider provider = backpacks();
           if (provider == null) {
               return;
           }
           provider.listByAccount(Account.player(player.getUniqueId()), 50).thenAccept(list ->
                   list.forEach(data -> player.sendMessage(data.getUuid() + ": " + data.getSize() + " slots"
                           + (data.isLocked() ? ", locked" : ""))));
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

`CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit)`, with `limit` at least 1. `BackpackData` (`io.github.mcvalac.mcbackpack.api.model`) has `getUuid()`, `getTexture()`, `getSize()`, `getContent()`, `isLocked()`, `getPwdHash()` and `getOwner()` (an `Optional<Account>`). A backpack without an owner is in no list.

## Threads and Failures

The future completes on a storage thread, not on a game thread. Go back to the player with `scheduler.runForEntity(player, task)` before you touch the player or an inventory; on Folia that is the player's own region. Sending a chat message is safe as shown. An empty list means there are none or the storage cannot be read, so do not treat it as proof that a player has none before giving a free one.

## Without the Plugin

`backpacks()` gives null and the method does nothing, so your plugin keeps running. With `depend` the check is still harmless.

## Verification

1. Create a backpack with `/bp create` as an operator and use it.
2. Call `show(player)`: it is listed.
