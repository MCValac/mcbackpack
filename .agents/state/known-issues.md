---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the mcbackpack repository.
tags:
  - agents/state
updated: 2026-12-22
---

# Known Issues

## No Live Server Test ^no-live-test

- **Where:** `bukkit/`, and the MySQL, PostgreSQL and MongoDB backends in `common/`
- **Symptom:** commands, listeners and the entry point run in no test, only their parts that need no server; the three database servers are never connected to. No live server run is recorded.
- **Workaround:** none.
- **Evidence:** [[gradle-build#Tests]].

## Two Servers on One Database Do Not Lock a Backpack ^no-cross-server-lock

- **Where:** `bukkit.session.BackpackSessions`
- **Symptom:** the reservation of an open backpack is in memory. Two copies of the same item opened on two servers that share a database at the same moment overwrite each other's contents.
- **Workaround:** none; a real item can only be on one server at a time.
- **Evidence:** no storage contract has a lock, see [[backpack-sessions]].

## Contents Not Stored Are Lost in a Crash ^unsaved-in-memory

- **Where:** `bukkit.session.BackpackSessions`
- **Symptom:** contents a failing database refused stay in memory until the backpack is closed again or the server stops. A crash before that loses them.
- **Workaround:** repair the database, then have the player open and close the backpack.
- **Evidence:** [[backpack-sessions#Flow]].

## A Backpack Fits Inside a Bundle or Shulker Box ^nested-containers

- **Where:** `bukkit.listener.util.HandleInventoryRestrict`
- **Symptom:** only a backpack item itself is kept out of an open backpack. One inside a bundle or shulker box can be put in, also into itself, and is then out of reach.
- **Workaround:** none.
- **Evidence:** `isBackpack` checks the item, not what it contains.
