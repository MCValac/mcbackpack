---
name: Command Visibility
description: Players are told only about the commands they may use.
tags:
  - agents/history
date: 2026-12-28
---

# Command Visibility

The owner reported that the plugins told players about operator commands. Bukkit prints the `usage` of `plugin.yml` to
everyone, whatever they may do, and sends a command without a `permission` to every client.

- Added: The password commands have permissions: `mcbackpack.setpwd`, `mcbackpack.changepwd` and `mcbackpack.deletepwd`. Everyone has them, so nothing changes until you take one away.
- The server no longer prints the operator commands of MCBackpack to every player: the usage line of `/bp` only points to `/bp help`, which lists what the reader may use.
- The server hides `/bp` from a player who has none of its permissions.
- Tab completion offers no arguments of a subcommand the player may not use, and `/bp setpwd` suggests `changepwd` and `deletepwd` only to someone who may use them.

## Tests

- `CommandVisibilityTest` fails when a command has no declared node or its `usage` names subcommands.

## Verification

- `./gradlew build` passed on 2026-12-28. Not run on a live server.
