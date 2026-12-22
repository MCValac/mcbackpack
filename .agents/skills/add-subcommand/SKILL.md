---
name: add-subcommand
description: Add a /bp subcommand as an IBackpackCommandHandle registered in MCBackpackCommandManager. Use when /bp gains a subcommand.
metadata:
  tags: agents/skill area/commands
  related: "module-layout code-style plugin-descriptors"
  updated: "2026-12-22"
---

# Add a Backpack Subcommand

`/bp` (alias `/backpack`) dispatches through `bukkit/command/MCBackpackCommandManager`.
Help and tab completion are generated from its subcommand map, so a registered handle
appears in both.

## When to Use

- `/bp` gains a subcommand.

## Steps

1. **Write the handle.** Create a class in `bukkit/command/util/` extending
   `PlayerCommand`, or `HeldBackpackCommand` when it changes the held backpack: `run(player, args)` receives the arguments after the
   subcommand name, `getHelp()` returns the help line, and `getPermission()` returns the
   node or `null` for everyone. Storage calls return futures from `MCBackpackProvider`;
   player or inventory work scheduled from them goes through the MCLibs
   `PlatformScheduler` (see [[platform-scheduling|Platform Scheduling]]). Follow the
   [[code-style|Code Style]].
2. **Register it.** Add `subcommands.put("{name}", new ...)` in the
   `MCBackpackCommandManager` constructor, before `help`.
3. **New node?** Declare it under `permissions:` in `platforms/engine/src/main/resources/plugin.yml` ([[plugin-descriptors]]).
4. **Item applicator?** If the subcommand hands out an item that acts on click, add the
   matching `LHandle*` listener in `bukkit/listener/util/` and register it in
   `MCBackpackPlugin.registerListeners`, as `create` and `texture` do.
5. **Docs.** Update the `/bp` subcommand list in `README.md` and `wiki/requirements.md`.

## Verification

- Run the build from [Build and Test](../build-and-test/SKILL.md) and confirm it passes.
