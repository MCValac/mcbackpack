---
name: 2026-11-14 Shared Accounts
description: Task record for MCBackpack 2.1.0, the shared accounts table every backpack owner is registered in, and the MCMultiverse and MCRealm soft depends
tags:
  - agents/history
  - area/backpack
date: 2026-11-14
related:
  - "[[host-bridges]]"
---

# 2026-11-14 Shared Accounts

**Status:** done

*Opened on project version 2.0.0; closed on 2.1.0.*

## Goal

MCMultiverse and MCRealm keep a shared `accounts` table that every plugin keyed by
`account_type` + `account_uuid` can register its accounts in. MCBackpack creates the same
table with the same statement, registers an owner before it writes one, and points the
owner columns of `mcbackpacks` at it. Every `plugin.yml` soft depends on MCMultiverse and
MCRealm, so when either is installed it loads first and creates the table.

## Objective

* `accounts` is created with the shared statement for SQLite, MySQL and PostgreSQL, byte
  for byte; a unit test pins the SHA-256 of each.
* An owner is inserted into `accounts` if missing before a backpack is created for it or
  claimed by it.
* `mcbackpacks` declares `account_type` and `account_uuid` in its `CREATE TABLE` with the
  shared column types, and a composite foreign key to `accounts`.
* MongoDB registers owners in an `accounts` collection with the same fields.
* The central backend is untouched; `account_property` is not created.
* `softdepend: [MCIdentity, MCAgents, MCMultiverse, MCRealm]` on every platform.
* The build passes; the chain merges in order and Publish and Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Version | `2.1.0`: the schema changes, the API does not. |
| The in-place owner column migration | Removed. The columns are part of `CREATE TABLE` now, and nothing is in production. |
| PostgreSQL `UUID` columns | The JDBC URL sets `stringtype=unspecified`, so bound strings are typed by the server and every statement stays shared. |
| `ON DELETE` on the foreign key | None (the default restrict): deleting an account must not delete backpacks. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `plan/shared-accounts` | #23 |
| 2 | Shared accounts table | `feat/shared-accounts` | #24 |
| 3 | Soft depend on MCMultiverse and MCRealm | `chore/softdepend-universe` | #25 |
| 4 | Release | `release/2.1.0` | #26 |

## Progress

### Task 1, plan/shared-accounts

* Added this record.
* Next: task 2 creates the shared table.

### Task 2, feat/shared-accounts

* `schema/accounts/{sqlite,mysql,postgresql}.sql` hold the shared statement byte for byte;
  `SharedAccountsTest` pins their SHA-256.
* `SharedAccounts` creates the table and inserts an owner if missing;
  `BackpackAccountColumns` creates `mcbackpacks` with the owner columns and the foreign
  key, and registers the owner before `createOwned` and `claim`. The in-place column
  migration and its test are gone.
* MongoDB registers owners in an `accounts` collection with a unique index.
* `README.md` and `wiki/system.md` describe the shared table.
* Local checks: the build passes; the PostgreSQL backend was also run against a local
  PostgreSQL 16. MySQL had no local server.
* Next: task 3 adds the soft depends.

### Task 3, chore/softdepend-universe

* Every `plugin.yml` soft depends on `[MCIdentity, MCAgents, MCMultiverse, MCRealm]`.
* `wiki/api.md`, `wiki/tools.md` and `wiki/requirements.md` show the new list.
* Next: task 4 cuts `2.1.0`.

### Task 4, release/2.1.0

* Set `project-version` to `2.1.0` and added `wiki/logs/2/1/0/CHANGELOG.md`.
