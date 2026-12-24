---
name: mcbackpack-manage-password
description: Lets another plugin set, check or remove the password of a MCBackpack backpack. Use it for your own lock menu, command or admin reset.
metadata:
  tags: agents/skill plugin/mcbackpack
  updated: "2026-12-24"
---

# Manage a Backpack Password

Sets, checks and removes the password that a backpack asks for.

## When to Use

- You offer your own menu or admin command for backpack passwords.

## Prerequisites

- MCBackpack 4.0.0 or newer and its required plugin MCLibs 0.2.0 or newer on the server, with `enable: true` in `plugins/MCBackpack/config.yml`.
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
       compileOnly 'org.spigotmc:spigot-api:26.3-R0.1-SNAPSHOT'
       compileOnly 'io.github.mcvalac:mcbackpack-api:4.0.0'
       compileOnly 'io.github.mcvalac:mcbackpack-common:4.0.0'
       compileOnly 'io.github.mcengine:plugin-libs-api:0.2.0'
       compileOnly 'io.github.mcengine:plugin-libs-bukkit:0.2.0'
   }
   ```

   Never shade them into your jar.

## Steps

1. Pass the identifier of the backpack and the password as typed. A backpack item carries its identifier as a text in its persistent data under `mcbackpack:backpack_uuid`.

   ```java
   package com.example.myplugin;

   import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
   import org.bukkit.entity.Player;
   import org.bukkit.plugin.Plugin;

   public final class BackpackLock {

       private final Plugin plugin;

       public BackpackLock(Plugin plugin) {
           this.plugin = plugin;
       }

       public void lock(Player player, String uuid, String password) {
           MCBackpackProvider provider = backpacks();
           if (provider != null) {
               provider.setPwd(uuid, password).whenComplete((done, error) ->
                       player.sendMessage(error == null ? "Locked." : "The password was not stored."));
           }
       }

       public void unlock(Player player, String uuid, String password) {
           MCBackpackProvider provider = backpacks();
           if (provider != null) {
               provider.deletePwd(uuid, password).thenAccept(removed ->
                       player.sendMessage(removed ? "Unlocked." : "Wrong password."));
           }
       }

       public void change(Player player, String uuid, String oldPassword, String newPassword) {
           MCBackpackProvider provider = backpacks();
           if (provider != null) {
               provider.checkPwd(uuid, oldPassword).thenAccept(valid -> {
                   if (valid) {
                       lock(player, uuid, newPassword);
                   } else {
                       player.sendMessage("Wrong password.");
                   }
               });
           }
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

- `CompletableFuture<Void> setPwd(String uuid, String password)` sets or replaces it without checking the old one.
- `CompletableFuture<Boolean> checkPwd(String uuid, String input)` holds true when the input matches or there is no password.
- `CompletableFuture<Boolean> deletePwd(String uuid, String input)` removes it when the input matches. With a null input it removes it without a check: only for administrators.

## Threads and Failures

The future completes on a storage thread, not on a game thread. Go back to the player with `scheduler.runForEntity(player, task)` before you touch the player or an inventory; on Folia that is the player's own region. Sending a chat message is safe as shown. `setPwd` fails when nothing was stored. `checkPwd` and `deletePwd` answer false when the storage cannot be read. Never log a password. Operators open locked backpacks without it.

## Without the Plugin

`backpacks()` gives null and the method does nothing, so your plugin keeps running. With `depend` the check is still harmless.

## Verification

1. Call `lock`, then right click the backpack as a player who is not an operator: it asks for the password.
2. Call `unlock` with that password: it opens at once.
