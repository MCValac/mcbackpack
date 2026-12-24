---
name: mcbackpack-change-texture
description: Lets another plugin change the head texture stored for a MCBackpack backpack and show it on the item. Use it for cosmetics or skins of backpacks.
metadata:
  tags: agents/skill plugin/mcbackpack
  updated: "2026-12-24"
---

# Change the Texture of a Backpack

Stores a new head texture for the held backpack and applies it to the item.

## When to Use

- You sell or reward backpack skins.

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

1. A backpack item carries its identifier as a text in its persistent data under `mcbackpack:backpack_uuid`. Change the item with `SkullTextures` of MCLibs, and store the texture:

   ```java
   package com.example.myplugin;

   import io.github.mcengine.mclibs.bukkit.item.SkullTextures;
   import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
   import org.bukkit.NamespacedKey;
   import org.bukkit.entity.Player;
   import org.bukkit.inventory.ItemStack;
   import org.bukkit.inventory.meta.SkullMeta;
   import org.bukkit.persistence.PersistentDataType;
   import org.bukkit.plugin.Plugin;

   public final class BackpackSkin {

       private final Plugin plugin;

       public BackpackSkin(Plugin plugin) {
           this.plugin = plugin;
       }

       /** Call on the player's thread with a Base64 texture. */
       public void apply(Player player, String texture) {
           MCBackpackProvider provider = backpacks();
           ItemStack item = player.getInventory().getItemInMainHand();
           if (provider == null || !(item.getItemMeta() instanceof SkullMeta meta)) {
               return;
           }
           String uuid = meta.getPersistentDataContainer()
                   .get(NamespacedKey.fromString("mcbackpack:backpack_uuid"), PersistentDataType.STRING);
           if (uuid == null) {
               return;
           }
           SkullTextures.apply(meta, texture);
           meta.getPersistentDataContainer()
                   .set(NamespacedKey.fromString("mcbackpack:backpack_texture"), PersistentDataType.STRING, texture);
           item.setItemMeta(meta);
           provider.setTexture(uuid, texture).exceptionally(error -> {
               plugin.getLogger().warning("The texture of backpack " + uuid + " was not stored: " + error);
               return null;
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

`CompletableFuture<Void> setTexture(String uuid, String texture)` changes only the stored record, not any item.

## Threads and Failures

`apply` runs on the player's thread. The future completes on a storage thread and fails when nothing was stored.

## Without the Plugin

`backpacks()` gives null and the method does nothing, so your plugin keeps running. With `depend` the check is still harmless.

## Verification

1. Hold a backpack and call `apply` with a texture: the head changes.
2. `provider.open(uuid)` then holds that texture in `getTexture()`.
