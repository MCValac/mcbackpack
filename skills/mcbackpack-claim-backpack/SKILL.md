---
name: mcbackpack-claim-backpack
description: Lets another plugin record the owner of a MCBackpack backpack that has none. Use it when your plugin created backpacks without an owner and later knows whose they are.
metadata:
  tags: agents/skill plugin/mcbackpack
  updated: "2026-12-24"
---

# Claim a Backpack without an Owner

Records an account as the owner of a backpack that has none yet.

## When to Use

- You create backpacks before you know the player, such as loot, and record the owner when one gets it.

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
       compileOnly 'io.github.mcvalac:mcbackpack-api:4.2.1'
       compileOnly 'io.github.mcvalac:mcbackpack-common:4.2.1'
       compileOnly 'io.github.mcengine:plugin-libs-api:0.5.0'
       compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.5.0'
   }
   ```

   Never shade them into your jar.

## Steps

1. Claim it for the player. An owner that is already recorded stays:

   ```java
   package com.example.myplugin;

   import io.github.mcengine.mclibs.api.account.Account;
   import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
   import org.bukkit.entity.Player;
   import org.bukkit.plugin.Plugin;

   public final class BackpackClaim {

       private final Plugin plugin;

       public BackpackClaim(Plugin plugin) {
           this.plugin = plugin;
       }

       public void claim(Player player, String uuid) {
           MCBackpackProvider provider = backpacks();
           if (provider == null) {
               return;
           }
           provider.claim(uuid, Account.player(player.getUniqueId())).thenAccept(claimed ->
                   player.sendMessage(claimed ? "The backpack is yours now." : "It has an owner already."));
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

`CompletableFuture<Boolean> claim(String uuid, Account owner)` holds true when the owner was recorded, and false when the backpack has an owner, does not exist or the storage cannot be read. Ownership only decides in which list a backpack shows; whoever holds the item can open it. MCBackpack itself claims a backpack without an owner for the first player who opens it.

## Threads and Failures

The future completes on a storage thread, not on a game thread. Go back to the player with `scheduler.runForEntity(player, task)` before you touch the player or an inventory; on Folia that is the player's own region. Sending a chat message is safe as shown.

## Without the Plugin

`backpacks()` gives null and the method does nothing, so your plugin keeps running. With `depend` the check is still harmless.

## Verification

1. Create a backpack with a null owner: `provider.create(uuid, "", 27, null)`.
2. Call `claim(player, uuid)`: it answers yes, and a second call answers no.
