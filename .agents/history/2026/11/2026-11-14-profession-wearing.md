---
name: 2026-11-14 Profession Wearing
description: Task record for MCBackpack 2.0.0, every backpack owned by the player account and the MCIdentity bridge reading only the worn profession
tags:
  - agents/history
  - area/backpack
date: 2026-11-14
related:
  - "[[host-bridges]]"
---

# 2026-11-14 Profession Wearing

**Status:** done

*Opened on project version 1.4.0; closed on 2.0.0.*

## Goal

MCIdentity 5.0.0 replaced identities with profession wearing: one character per player
UUID, wearing one profession at a time, and it no longer exposes `getActiveIdentity`. A
backpack is no longer owned per identity, so MCBackpack records every owner as the player
account. The reflective bridge keeps only what 5.0.0 still offers: whether MCIdentity is
ready, and the profession a player wears.

## Objective

* Every owner is `account_type = player`, `account_uuid` = the player UUID; the
  `(account_type, account_uuid)` pair stays in every table and API contract.
* `MCIdentityBridge` binds `hasDatabase` and `getActiveProfession(UUID)` only;
  `MCIdentitySupport.activeIdentity` is removed and `activeProfession` stays.
* `IdentitySource`, `PlayerAccounts.identities`, `Account.IDENTITY` and
  `Account.identity(UUID)` are removed; `AccountBinding` always binds `PlayerAccounts.players()`.
* `softdepend: [MCIdentity, MCAgents]` stays, so MCIdentity loads first for the profession helper.
* The build passes; the chain merges in order and Publish and Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Keep the MCIdentity bridge | Yes, for `activeProfession` only, so a server can still gate backpacks by profession. |
| Legacy identity owners | None kept. Nothing is in production, so no migration or fallback. |
| Version | `2.0.0`: the `api` loses `Account.IDENTITY` and `Account.identity(UUID)`. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `plan/profession-wearing` | #20 |
| 2 | Own backpacks by the player | `refactor/profession-wearing` | #21 |
| 3 | Release | `release/2.0.0` | #22 |

## Progress

### Task 1, plan/profession-wearing

* Added this record.
* Next: task 2 removes the identity account.

### Task 2, refactor/profession-wearing

* `AccountBinding` always binds `PlayerAccounts.players()`; `IdentitySource`,
  `PlayerAccounts.identities`, `Account.IDENTITY` and `Account.identity(UUID)` are gone.
* `MCIdentityBridge` binds `hasDatabase` and `getActiveProfession(UUID)` only, and
  `MCIdentitySupport.activeIdentity` is removed.
* README, INDEX.md, `wiki/system.md`, `wiki/tools.md`, `wiki/requirements.md` and
  `wiki/api.md` describe backpacks owned by the player account.
* Local checks: `common` and `tools` tests pass.
* Next: task 3 cuts `2.0.0`.

### Task 3, release/2.0.0

* Set `project-version` to `2.0.0` and added `wiki/logs/2/0/0/CHANGELOG.md`.
