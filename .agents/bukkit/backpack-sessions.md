---
name: Backpack Sessions
description: How an open backpack is reserved, locked and stored so its items are never lost or copied, and what every change to that path must preserve.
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
updated: 2026-12-26
---

# Backpack Sessions

## Flow

1. `BackpackOpener.open` reserves the backpack in `BackpackSessions`, locks it in the storage, which also reads it, and shows it on the player's thread. The backpack must be in one of the player's hands. A second request is refused while it is reserved here or locked by another server.
2. A backpack with a password is released again and `PasswordDialog` asks in chat. The right password starts over at step 1, so the contents shown are the current ones.
3. `HandleInventoryClose` hands the inventory to `BackpackSessions.close`. `ContentsLimit` gives the largest items back to the player while the text is longer than `BackpackData.MAX_CONTENT_LENGTH`. The save gives the lock back, and only then the reservation goes.
4. Contents that could not be stored stay in memory and in the local database of MCLibs under the key `backpack-{uuid}` (three lines: backpack, lock holder, contents), through `UnsavedBackpacks`. The backpack stays reserved and locked. `BackpackSessions.refresh` renews all locks and tries again every 30 seconds.
5. `MCBackpackLifecycle.stop` calls `BackpackSessions.shutdown`: it closes the open inventories, writes what is kept to the local database, stores everything and waits up to 20 seconds. A kept text goes once its contents are stored. The provider is unregistered and `TrackedBackpackDB.close` waits for the other changes and closes the database.
6. The next start reads the kept texts and stores them with the holder of the old run before those backpacks can open. When another server took the lock over since, the contents move to `replaced-{uuid}-{millis}` and are not written. The new key is written before the old one is deleted.

## Passwords

- Passwords are typed in chat only, never in a command. `PasswordPrompts` holds one question for each player for 60 seconds. `HandleChatInput` hides the message, also one that comes too late or while a password is checked.
- What was typed counts only while the player still holds the backpack.
- `PasswordGuesses` counts wrong passwords for each player and for each backpack: five are free, then the next one waits 30 seconds, doubled each time up to one hour. The right password clears the count. It is in memory.

## Rules and Invariants

- A change (`create`, `setPwd`, `lock`, `renew`, `unlock`, `save`, `setTexture`) must fail its future when the storage did not answer. `renew` and `save` answer false when the lock is not the holder's. Reads answer null, false or an empty list instead.
- Every path that reserves a backpack and does not show it must call `BackpackSessions.release`, which gives the lock back before the reservation.
- `store` runs once at a time for each backpack: a second save that arrives late would pass the lock check of the next session.
- The inventory of a backpack is only built in `BackpackHolder.render`, and only for a locked backpack.
- An item is stamped or used up only after the database confirmed the change it stands for.
- Bukkit disables plugins before it closes players' inventories, and a disabled plugin gets no events, so `shutdown` cannot rely on the close event.

Why: [[0009-lock-an-open-backpack]] and [[0011-unsaved-items-in-the-local-database]]. Limits: [[known-issues]].
