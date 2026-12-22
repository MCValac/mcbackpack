# Changelog — 3.0.0

**Released:** 2026-12-22

A smaller and safer MCBackpack. Several ways to lose the items of a backpack are closed, and
the code it shared with other MCEngine family plugins now comes from the MCLibs plugin. This
is a major version because MCLibs is required and the published libraries change.

## Added

- When the server stops and the database refuses the contents of a backpack, they are written
  to `plugins/MCBackpack/unsaved/{backpack uuid}.txt`.
- The `mcbackpack-tools` library is published next to the other three.

## Changed

- MCBackpack needs the MCLibs plugin, 0.1.0 or newer.
- MCAgents stays optional. The AI tools need MCAgents 7.0.0 or newer.
- A backpack that is open, or whose contents are still being stored, cannot be opened a
  second time. The player is told it is still in use.
- A database whose tables cannot be created, and a `central` backend without `url` or `token`,
  stop the plugin at startup with a clear message instead of failing on every request.
- For plugin developers: a future of `create`, `setPwd`, `changePwd`, `save` or `setTexture`
  completes exceptionally when the change was not stored.
- For plugin developers: `Account` is `io.github.mcengine.mclibs.api.account.Account`, and its
  identifier is a `UUID`. The plugin class is
  `io.github.mcvalac.mcbackpack.bukkit.MCBackpackPlugin`.
- The build uses `io.github.mcengine.build-logic` 0.3.0 from the Gradle Plugin Portal and reads
  the MCLibs libraries from GitHub Packages.

## Removed

- Passwords in the older SHA-256 format are no longer accepted.
- Library methods: the `open` and `save` variants that also took a player UUID, which nothing
  read.
- Library classes: `PlayerAccounts` (use `Account.player`), `AbstractMCBackpackPlugin` (use
  `MCBackpackPlugin`), `SharedAccounts`, `SkullTextures`, `Schedulers`, `PluginTool`,
  `ToolCaller` and `MCAgentsToolAdapter` (use the MCLibs classes).

## Fixed

- Items put into a backpack were lost without a word when it could not be stored on close.
  The player and the console are told now, and the contents are kept until they are stored.
- Items were lost when the server stopped while a backpack was open.
- Opening a backpack again before its contents were stored, or from two copies of the item,
  showed old contents and could copy or lose items.
- A backpack opened with its password showed what it held when the password was asked for.
- A creation item was used up, and gave a backpack that never opens, when the database refused
  the new backpack. A quick second click could give a finished backpack a new identifier.
- A creation item now also works from the off hand.
- The off-hand key could put a backpack inside a backpack.
- `/bp create` with a full inventory lost the item. It is dropped at your feet now.
- Password prompts were not safe on Folia, and a prompt survived leaving the server.
- Setting or changing a password, and applying a texture, said it worked when it was not stored.
- Stopping the server closed the database before the last changes were stored.

## Security

- The central server token is only ever sent to the configured server, never to the target of
  a redirect.

## Upgrading

1. Install MCLibs 0.1.0 or newer. If you use the AI tools, install MCAgents 7.0.0 or newer.
2. Replace the MCBackpack jar and restart. Tables, items, commands, permission nodes and
   `config.yml` are unchanged.
3. If a player's old password is refused, it was stored in the SHA-256 format. Hold the
   backpack as an operator and run `/bp deletepwd`, then let the player set a new one.
4. After a stop with database trouble, look in `plugins/MCBackpack/unsaved/`. See
   [Keeping items safe](https://github.com/MCValac/mcbackpack/blob/master/wiki/system.md#keeping-items-safe).
5. Plugins built against MCBackpack: use the 3.0.0 libraries, add
   `io.github.mcengine:plugin-libs-api:0.1.0`, use the replacements above, and handle a failed
   future of a change.
