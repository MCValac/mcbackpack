---
name: 0004 Reference the Shared Accounts Table
description: Every backpack owner is registered in the shared accounts table, created with the same statement as the other plugins that share it.
tags:
  - agents/decision
date: 2026-11-14
status: accepted
related:
  - "[[host-bridges]]"
  - "[Add a Database Backend](../skills/add-database-backend/SKILL.md)"
---

# 0004 Reference the Shared Accounts Table

## Context

Several plugins keyed by `account_type` and `account_uuid` share one `accounts` table, and whichever plugin creates it first must create it correctly.

## Decision

The `accounts` table is created by the MCLibs `SharedAccounts`, the one place its statements are written. An owner is registered before a backpack is created for it or claimed by it, and `mcbackpacks` has a composite foreign key to `accounts`. MCMultiverse and MCRealm are soft dependencies so they enable first.

## Consequences

- A new SQL dialect needs support in MCLibs' `SharedAccounts` first.
- The in-place owner column migration was removed; databases start empty.

## Evidence

- `common/src/main/java/io/github/mcvalac/mcbackpack/common/db/sql/SqlDialect.java`
- [[2026-11-14-shared-accounts]]
