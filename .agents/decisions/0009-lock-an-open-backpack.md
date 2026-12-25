---
name: 0009 Lock an Open Backpack
description: Every storage backend keeps one lock per backpack, and only its holder writes the contents.
tags:
  - agents/decision
date: 2026-12-25
status: accepted
related:
  - "[[backpack-sessions]]"
  - "[[0007-central-routes-under-api-mcbackpack]]"
---

# 0009 Lock an Open Backpack

## Context

The contents live in the storage and not in the item. Reservations were only in the memory of one server, so a second server could read old contents while the first still had newer ones, and a late save could overwrite newer contents. Items were copied or lost.

## Decision

- `mcbackpacks` has `lock_holder` and `lock_time`. `lock` takes a free, stale or own lock and reads the backpack. `save` writes the contents and gives the lock back in one statement, only for the holder.
- The holder is a random UUID of one server run, never a setting. A copied server folder is another holder.
- A lock is stale after 120 seconds without a renewal, measured with the clock of the database. The plugin renews every 30 seconds with an asynchronous timer, which a slow server does not delay.
- Contents that could not be stored keep the lock and the reservation, and are tried again with the holder they were closed under, also after a restart.
- Other plugins change contents with `MCBackpackProvider.edit`, which uses the same lock.

## Consequences

- When a server crashes, its open backpacks stay closed for up to 120 seconds.
- A table made by an older version lacks the two columns. There is no migration.
- When another server took a stale lock, the contents of the first are put aside in `unsaved/*.replaced` and never written.
