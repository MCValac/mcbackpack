# Changelog: 4.7.0

**Released:** 2026-12-28

Players are told only about the commands they may use.

## Added

- The password commands have permissions: `mcbackpack.setpwd`, `mcbackpack.changepwd` and `mcbackpack.deletepwd`. Everyone has them, so nothing changes until you take one away.

## Fixed

- The server no longer prints the operator commands of MCBackpack to every player: the usage line of `/bp` only points to `/bp help`, which lists what the reader may use.
- The server hides `/bp` from a player who has none of its permissions.
- Tab completion offers no arguments of a subcommand the player may not use, and `/bp setpwd` suggests `changepwd` and `deletepwd` only to someone who may use them.

## Upgrading

Stop the server, replace the jar and start it. Permissions you set stay as they are. Update MCLibs to 0.13.1 too, which answers `help` for commands that have no help of their own.
