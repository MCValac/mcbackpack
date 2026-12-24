# Changelog — 4.0.0

**Released:** 2026-12-24

The whole API is now `MCBackpackProvider`. Plugins that used the old interface or the static
accessor need a change. Stored data, commands, permissions and config did not change.

## Added

- `MCBackpackProvider` is registered with Bukkit's services manager.
- Skills in `skills/` for creating, listing, reading and filling backpacks, managing passwords,
  changing textures and claiming backpacks.

## Changed

- MCIdentity, when installed, must be 7.0.0 or newer. MCBackpack still works without it.

## Removed

- `IMCBackpackProvider`, `MCBackpackProvider.getProvider()` and `MCBackpackPlugin.getProvider()`.
- `changePwd` (use `setPwd`), `create` without an owner (pass null) and `close` on the provider.
