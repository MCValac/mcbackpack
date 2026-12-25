---
name: Security Audit
description: A lock for each open backpack, contents that survive every failure, passwords only in chat, and signed or encrypted connections.
tags:
  - agents/history
date: 2026-12-25
---

# Security Audit

## Items

- Two servers could show the same contents, and a late save could overwrite newer ones. Each backend now locks a backpack while it is open, see [[0009-lock-an-open-backpack]].
- Contents too large for the storage were never stored, and the old ones came back. The largest items now go back to the player before the save. Contents are compressed with `StoredItems` of MCLibs, which also refuses crafted Java objects. The own item codec is gone.
- Files in `unsaved/` were never read. The next start stores them before the backpack opens. They are also written when a save fails, so a crash loses nothing.
- `MCBackpackProvider.save` is replaced by `edit`, which locks the backpack.
- The player file is saved when a backpack is closed.
- A backpack inside a bundle, shulker box or other container cannot go into a backpack.

## Passwords

- `/bp setpwd`, `changepwd` and `deletepwd` take no password. It is typed in chat, so no log has it.
- A backpack opens, and a password counts, only while the player holds the item. A question ends after 60 seconds.
- Wrong passwords are limited for each player and backpack. The hash is made after the database connection is given back, with 600,000 rounds.

## Connections and AI

- MCLibs 0.8.0: signed central requests with an issued key, no `http` to another machine, encrypted MySQL and PostgreSQL connections. `ssl: true` checks the certificate.
- `mcbackpack_list_my_backpacks` shows contents only of backpacks the player carries, and decodes them off the game threads.
- The MCLibs libraries are named `mclibs-*` from 0.8.0 on, because the owner renames the repository to `mclibs`.
