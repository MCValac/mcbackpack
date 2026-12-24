---
name: add-subcommand
description: Add a /bp subcommand as an IBackpackCommandHandle registered in MCBackpackCommandManager. Use when /bp gains a subcommand.
metadata:
  tags: agents/skill area/commands
  related: "module-layout platform-scheduling"
  updated: "2026-12-24"
---

# Add a Backpack Subcommand

`/bp` (alias `/backpack`) dispatches through `bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/command/MCBackpackCommandManager.java`. Help and tab completion come from its subcommand map.

## When to Use

- `/bp` gains a subcommand.

## Steps

1. Create a class in `bukkit/command/util/` extending `PlayerCommand`, or `HeldBackpackCommand` when it changes the held backpack: `run(player, args)` gets the arguments after the subcommand name, `getHelp()` the help line, `getPermission()` the node or null for everyone. Storage goes through `MCBackpackProvider`, whose futures complete off the game threads: player or inventory work then goes through the MCLibs `PlatformScheduler` (`runForEntity`). Import classes, write comments in English.
2. Add `subcommands.put("{name}", new ...)` in the `MCBackpackCommandManager` constructor, before `help`.
3. Declare a new node under `permissions:` in `platforms/engine/src/main/resources/plugin.yml`.
4. If it hands out an item that acts on click, add the `LHandle*` listener in `bukkit/listener/util/` and register it in `MCBackpackLifecycle.registerListeners`.
5. Update the `/bp` subcommand list in `README.md` and `wiki/requirements.md`.

## Verification

- Export `GITHUB_ACTOR` and a `GITHUB_TOKEN` with `read:packages`, run `./gradlew build` and confirm `BUILD SUCCESSFUL`.
