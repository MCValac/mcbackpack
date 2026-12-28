# Changelog: 4.8.0

**Released:** 2026-12-28

MCBackpack keeps an event log and an audit log.

## Added

- `/bp log events` shows what happened, and `/bp log audit` who changed what, with filters for the player, the type, the severity, the time and the server. Both need `mcbackpack.log`, which operators have. Whoever has it can also ask the AI, with `/bp ask`.
- Entries of MCBackpack itself:
  - `backpack.created`: A backpack was made: its id, size and owner.
  - `backpack.claimed`: A player took over a backpack without an owner.
  - `backpack.opened`: A backpack was opened, or was open on another server.
  - `backpack.stored`: The items were stored. Which items is never written.
  - `backpack.texture_changed`: A backpack got another texture.
  - `backpack.password_set`: A backpack got a password. The password is never written.
  - `backpack.password_tried`: Someone typed a password, and whether it was right.
  - `backpack.password_removed`: The password was removed.
- Every use of a command, every menu, every use of an AI tool, each changed setting, failed and slow database calls, warnings, the start and the stop are recorded too.

The log never holds chat, passwords, tokens, keys, addresses, coordinates or items.

## Upgrading

Stop the server, update MCLibs to 0.14.0 or newer, replace the jar and start the server. Permissions you set stay as they are. With `database.type: central` in MCLibs, the central server needs 1.8.0 or newer.
