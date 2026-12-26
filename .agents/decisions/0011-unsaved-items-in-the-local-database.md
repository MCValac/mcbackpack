---
name: 0011 Unsaved Items in the Local Database
description: What waits for the storage is kept in the local database of MCLibs, and the plugin writes no file for it.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
---

# 0011 Unsaved Items in the Local Database

## Context

The owner allows no plugin to use files on the disk; a plugin uses its memory and the database. Contents the storage refused were in `unsaved/*.txt`.

## Decision

- `UnsavedBackpacks` keeps them through `LocalData` of MCLibs, which is SQLite on this server alone, so it works while the shared storage is away.
- Contents that are put aside are written under their new key before the old key goes.

## Consequences

- MCLibs 0.12.0 is needed.
- Files an older version left in `unsaved/` are not read. This refines [[0009-lock-an-open-backpack]].
- `local.db` belongs to one server and must not be copied.
