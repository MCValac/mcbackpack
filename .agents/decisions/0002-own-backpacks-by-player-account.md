---
name: 0002 Own Every Backpack by the Player Account
description: Every backpack records the player account as its owner, as account_type player and the player UUID.
tags:
  - agents/decision
date: 2026-11-14
status: accepted
related:
  - "[[host-bridges]]"
---

# 0002 Own Every Backpack by the Player Account

## Context

MCIdentity 5.0.0 replaced identities with profession wearing, so a backpack could no longer be owned per identity. Backpacks were first keyed by `account_type` and `account_uuid` in 1.3.0.

## Decision

Every owner is `account_type = player` with the player UUID. The `(account_type, account_uuid)` pair stays in every table and API contract. `Account.IDENTITY` is removed; the MCIdentity bridge only reads the worn profession.

## Consequences

- `api` lost `Account.identity(UUID)`, a breaking change shipped as 2.0.0.
- No legacy identity owners and no migration are kept.

## Evidence

- `bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/listener/util/LHandleCreateBackpack.java`
- [[2026-11-14-profession-wearing]]
