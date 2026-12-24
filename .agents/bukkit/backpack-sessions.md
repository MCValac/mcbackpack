---
name: Backpack Sessions
description: How an open backpack is reserved, stored and kept in memory so its items are never lost or copied, and what every change to that path must preserve.
tags:
  - agents/domain
  - area/bukkit
related:
  - "[[module-layout]]"
  - "[[platform-scheduling]]"
source-paths:
  - bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/session/
  - bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/listener/util/HandleInventoryClose.java
  - common/src/main/java/io/github/mcvalac/mcbackpack/common/db/TrackedBackpackDB.java
updated: 2026-12-24
---

# Backpack Sessions

## Flow

1. `BackpackOpener.open` reserves the backpack in `BackpackSessions`, reads it, and shows it on the player's thread. A second request for the same backpack is refused while it is reserved.
2. A locked backpack is released again and its identifier is kept in `PasswordInputManager`. The right password starts over at step 1, so the contents shown are the current ones.
3. `HandleInventoryClose` hands the inventory to `BackpackSessions.close`. The contents stay in memory until the database confirms them, and only then may the backpack open again.
4. Contents that could not be stored stay in memory. The next open shows them instead of the stored ones, and the next close stores them.
5. `MCBackpackPlugin.onDisable` calls `BackpackSessions.shutdown`: it closes the open inventories, stores everything kept, waits up to 20 seconds, and writes what is left to `plugins/MCBackpack/unsaved/{uuid}.txt`. Then the provider is unregistered and `TrackedBackpackDB.close` waits for the other changes and closes the database.

## Rules and Invariants

- A change (`create`, `setPwd`, `save`, `setTexture`) must fail its future when it was not stored, also when no such backpack exists. Reads answer null, false or an empty list instead.
- Every path that reserves a backpack and does not show it must release it: nothing loaded, locked, unreadable, cancelled by another plugin, player gone.
- The inventory of a backpack is only built in `BackpackHolder.render`, and only for a reserved backpack.
- An item is stamped or used up only after the database confirmed the change it stands for.
- Bukkit disables plugins before it closes players' inventories, and a disabled plugin gets no events, so `shutdown` cannot rely on the close event.

Limits: [[known-issues]].
