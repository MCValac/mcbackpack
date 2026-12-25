---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mcbackpack repository.
tags:
  - agents/state
updated: 2026-12-25
---

# Known Issues

## No Live Server Test ^no-live-test

- **Where:** `bukkit/`, and the MySQL, PostgreSQL and MongoDB backends in `common/`
- **Symptom:** commands, listeners and the entry point run in no test, only their parts that need no server; the three database servers are never connected to. No live server run is recorded.
- **Workaround:** none.
- **Evidence:** [[gradle-build#Tests]].

## A Crash Can Repeat an Inventory of Another Plugin ^crash-with-inventory-plugin

- **Where:** `bukkit.listener.util.HandleInventoryClose`
- **Symptom:** the player file is saved when a backpack is closed, so a crash does not bring back items that are in the backpack now. With MCRealm or MCMultiverse the inventory is stored by that plugin at its own time. A crash before that can still repeat or lose the items moved last.
- **Workaround:** none.
- **Evidence:** no call reaches the page save of those plugins.

## Wrong Passwords Are Forgotten at a Restart ^guess-limit-in-memory

- **Where:** `bukkit.password.PasswordGuesses`
- **Symptom:** the count is in the memory of one server.
- **Workaround:** none; five free guesses for each restart or server do not help much.
- **Evidence:** [[backpack-sessions#Passwords]].
