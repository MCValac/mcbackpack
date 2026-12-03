---
name: Add a Backpack Subcommand
description: Add a /bp subcommand as an IBackpackCommandHandle registered in MCBackpackCommandManager.
---

# Add a Backpack Subcommand

`/bp` (alias `/backpack`) dispatches through `bukkit/command/MCBackpackCommandManager`.
Help and tab completion are generated from its subcommand map, so a registered handle
appears in both.

## Steps

1. **Write the handle.** Create a class in `bukkit/command/util/` implementing
   `IBackpackCommandHandle`: `invoke(sender, args)` receives the arguments after the
   subcommand name, `getHelp()` returns the help line, and `getPermission()` returns the
   node or `null` for everyone. Storage calls return futures from `MCBackpackProvider`;
   player or inventory work scheduled from them goes through `bukkit.scheduler.Schedulers`
   (see [Module Structure and Boundaries](../../architecture/structure.md)). Follow the
   [Code Style](../../rule/style.md).
2. **Register it.** Add `subcommands.put("{name}", new ...)` in the
   `MCBackpackCommandManager` constructor, before `help`.
3. **New node?** Declare it under `permissions:` in all four `plugin.yml` files.
4. **Item applicator?** If the subcommand hands out an item that acts on click, add the
   matching `LHandle*` listener in `bukkit/listener/util/` and register it in
   `AbstractMCBackpackPlugin.registerListeners`, as `create` and `texture` do.
5. **Docs.** Update the `/bp` subcommand list in `README.md` and `wiki/requirements.md`.
