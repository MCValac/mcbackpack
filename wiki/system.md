# System Architecture

[← Back to README](../README.md)

This document describes how MCBackpack is structured internally: its Gradle multi module
layout, the responsibilities of each layer, the data access model, the threading model, and the flow of a typical backpack operation. For the consumer facing API see
[Developer API Usage](api.md); for runtime options see [Configuration](configuration.md).

**Contents**

1. [Architectural style](#1-architectural-style)
2. [Module map](#2-module-map)
3. [Module responsibilities](#3-module-responsibilities)
4. [Data layer and backends](#4-data-layer-and-backends)
5. [Provider lifecycle](#5-provider-lifecycle)
6. [Threading](#6-threading)
7. [Data flow: opening a backpack](#7-data-flow-opening-a-backpack)
8. [Publishing model](#8-publishing-model)

---

## 1. Architectural style

MCBackpack is a **layered Gradle multi module** project. A single codebase produces one
universal plugin jar by isolating platform independent logic from the platform specific part:

- The **contract** and **data** layers (`api`, `common`) are pure Java with no Bukkit
  dependency.
- The **plugin** layer (`bukkit`) holds the entry point, commands and listeners, and compiles
  against the plain Spigot API. It also bundles the other modules into the single
  universal jar, the only distributed artifact.

Code other MCEngine family plugins also need — the scheduler, the AI contract, the shared
`accounts` table, head textures, the central HTTP client — comes from the
[MCLibs](https://github.com/MCEngine/mclibs) plugin, which must be installed.

---

## 2. Module map

```mermaid
graph TD
    api["api<br/>(interfaces & models)"]
    common["common<br/>(providers & DB backends)"]
    tools["tools<br/>(MCAgents AI tools)"]
    bukkit["bukkit<br/>(the plugin and the universal jar)"]

    common --> api
    bukkit --> common
    bukkit --> api
    bukkit --> tools
```

Only `api`, `common`, `tools`, and `bukkit` are published to GitHub Packages. The
universal jar `bukkit` builds is the only artifact distributed to server owners.

---

## 3. Module responsibilities

### api

Core interfaces and data models only — `IMCBackpackDB` and the
immutable `BackpackData` snapshot. Pure Java, no implementation. Every asynchronous operation
is expressed as a `CompletableFuture`.

### common

Platform independent logic: `MCBackpackProvider` (the one API file),
`common.db.TrackedBackpackDB` plus every database implementation
under `common.db.*` (SQLite, MySQL, PostgreSQL, MongoDB) and the Central REST client under
`common.central`. Pure Java, strictly responsible for getting and setting data.

### tools

The AI tools (`mcbackpack_list_my_backpacks`, `mcbackpack_get_held_backpack`, `mcbackpack_give_backpack`). Pure Java: it
reads backpacks through `BackpackToolPort`, which `bukkit` implements. See
[MCAgents AI Tools](tools.md).

### bukkit

The plugin on every server: `MCBackpackLifecycle`, commands (the `/bp` command
tree), listeners (interaction/GUI), managers, password prompts, the tab completer
and the optional MCIdentityProfessions profession helper. It compiles against the Spigot API and never
references Paper or Folia specific APIs. MCIdentityProfessions is bound by reflection
(`MCIdentityBridge`). It takes `tools` as `compileOnly`, so the published library does
not name it.

It also holds `plugin.yml` and `DefaultSettings`, and shades `api`/`common`/`tools` and itself
into the single universal jar distributed to server owners.

---

## 4. Data layer and backends

All persistence sits behind the `IMCBackpackDB` contract, so the active backend is an
implementation detail selected at startup by `database.type` in the settings:

| `database.type` | Implementation | Location |
|---|---|---|
| `sqlite` | Local SQLite file | `common.db` |
| `mysql` / `mariadb` | External MySQL/MariaDB | `common.db` |
| `postgresql` | External PostgreSQL | `common.db` |
| `mongodb` | External MongoDB | `common.db` |
| `central` | Remote HTTP REST client | `common.central` |

Each backend stores the same logical record: UUID, head texture, slot size, serialized
contents, a PBKDF2 password hash, and the owning account as `account_type` +
`account_uuid` — the key MCEconomy uses. Passwords are always hashed by the active backend;
the raw value is never persisted, and remote backends never return the stored hash.

### 4.1 Owner accounts

The owner is the account of the player who initialized the backpack: always `player` + the
player UUID (`Account.player(uuid)`). MCIdentity gives each player one
character that wears one profession at a time, so the profession worn never changes the
owner. It is recorded, never enforced: a backpack still opens for
whoever holds the item.

| Backend | Columns or fields | Index |
|---|---|---|
| SQLite | `account_type TEXT`, `account_uuid TEXT`, both nullable | `idx_mcbackpacks_account (account_type, account_uuid)` |
| MySQL | `account_type VARCHAR(50)`, `account_uuid VARCHAR(36)`, both nullable | the foreign key's own index |
| PostgreSQL | `account_type VARCHAR(50)`, `account_uuid UUID`, both nullable | `idx_mcbackpacks_account (account_type, account_uuid)` |
| MongoDB | `account_type`, `account_uuid` | ascending compound index |
| Central | `accountType`, `accountUuid` in the JSON body | the server's own |

A backpack created without an owner keeps a `NULL` owner until the first account that opens
it claims it (`claim` sets the owner only while it is still `NULL`).

### 4.2 The shared `accounts` table

Every owner is registered in `accounts`, the table MCBackpack shares with MCMultiverse,
MCRealm and every other plugin keyed by `account_type` + `account_uuid`:

| Column | SQLite | MySQL | PostgreSQL |
|---|---|---|---|
| `account_type` | `TEXT NOT NULL` | `VARCHAR(50) NOT NULL` | `VARCHAR(50) NOT NULL` |
| `account_uuid` | `TEXT NOT NULL` | `VARCHAR(36) NOT NULL` | `UUID NOT NULL` |
| `created_at` | `TIMESTAMP` | `TIMESTAMP` | `TIMESTAMPTZ` |
| `updated_at` | `TIMESTAMP` | `TIMESTAMP`, `ON UPDATE CURRENT_TIMESTAMP` | `TIMESTAMPTZ` |

The primary key is `(account_type, account_uuid)`. MCLibs holds the
statement of each dialect, so every plugin creates the same table. Whichever plugin starts first creates it;
`plugin.yml` soft depends on MCMultiverse and MCRealm so that, when installed, they start
first.

`mcbackpacks` declares `FOREIGN KEY (account_type, account_uuid) REFERENCES accounts
(account_type, account_uuid)`, and `common.db.sql.AbstractSqlBackpackDB` inserts the owner
into `accounts` if it is missing, in the same connection, before it creates or claims a
backpack for it. SQLite connections turn `PRAGMA foreign_keys` on, and the PostgreSQL URL
sets `stringtype=unspecified` so a bound account UUID string fills a `UUID` column. MongoDB
registers owners the same way in an `accounts` collection with the same four fields and a
unique index over the pair. The central backend leaves accounts to the server.
MCBackpack never creates `account_property`, which belongs to MCMultiverse and MCRealm.

The central backend calls `/api/mcbackpack` on `MCEngine/server-axum`. It sends
the owner on `POST /backpacks`, claims with `PUT /backpacks/{uuid}/owner`, and lists with
`GET /accounts/{type}/{uuid}/backpacks?limit=`. It locks an open backpack with
`POST /backpacks/{uuid}/lock`, which needs a server newer than 1.0.0. A change the server refuses
fails, so contents are kept until they are stored. A read it refuses finds nothing.

---

## 5. Provider lifecycle

`MCBackpackProvider` is the one API of the plugin: each function only delegates.
`MCBackpackLifecycle` wraps the configured database in `TrackedBackpackDB`, builds the provider
over it, wires the listeners and the `/bp` command, and registers the provider with Bukkit's
services manager. At disable it stores the open backpacks, unregisters the provider, and
closes the database, which first waits for changes still running. When the database cannot be
reached or its tables cannot be created, MCBackpack logs why and disables itself.

For the `central` backend the plugin additionally probes the server's unauthenticated
`/health` endpoint, retrying every 10 seconds while the server is unreachable. During an
outage players cannot open backpacks and are told to try again shortly; opening resumes
automatically once the server responds.

---

## 6. Threading

Every provider operation returns a `CompletableFuture` and completes on an asynchronous
thread. Thread confined Bukkit calls (inventories, entities) must be executed back on the
server thread. To stay correct across platforms, shared code never touches the Bukkit
scheduler directly — it goes through the MCLibs `PlatformScheduler` of the running server.
On Folia this maps to the region schedulers; on Spigot and Paper it maps to the classic
Bukkit scheduler.

---

## 7. Data flow: opening a backpack

```mermaid
sequenceDiagram
    participant Player
    participant Cmd as /bp (bukkit)
    participant Provider as MCBackpackProvider (common)
    participant DB as IMCBackpackDB backend
    participant Sched as PlatformScheduler (MCLibs)

    Player->>Cmd: run /bp or interact
    Cmd->>Provider: open(uuid)
    Provider->>DB: async read
    DB-->>Provider: BackpackData (or null)
    Provider-->>Cmd: CompletableFuture completes (async thread)
    Cmd->>Sched: runForEntity(player, ...)
    Sched-->>Player: open GUI on the server/region thread
```

Writes (`edit`, `setTexture`, `setPwd`, `changePwd`, `deletePwd`) follow the same pattern: the
provider performs the I/O asynchronously and the caller hops back to the server thread before
touching any Bukkit API.

### Keeping items safe

- A backpack opens only while the player holds it in one of their hands.
- While a backpack is open, and until its contents are stored, it is locked in the database. Nobody
  else can open it, on this or any other server that shares the database. When a server crashes, its
  open backpacks can be opened again after 120 seconds.
- When the contents cannot be stored, the player and the console are told. MCBackpack keeps them in
  memory and in the local database of MCLibs, `plugins/MCLibs/local.db`, keeps the backpack closed
  and tries again every 30 seconds.
- When the server stops, MCBackpack stores every open backpack first. What the database still
  refuses stays in the local database, and the next start stores it before the backpack can open.
  You have nothing to do. Do not delete `local.db`, and do not copy it to another server.
- Contents that came too late, because another server opened the backpack since, are not written.
  They stay in the local database under the key the console names, which begins with `replaced-`.
  Any SQLite viewer shows them, in the table `plugin_settings`.
- Contents may have 16,000,000 characters after compression. If a backpack holds more, the
  largest items go back to the player when it is closed.
- A new backpack item is only made once its record is stored. If that fails, the creation item
  is not used up.

### Passwords

`/bp setpwd`, `/bp changepwd` and `/bp deletepwd` work on the backpack in the main hand. They take
no password: MCBackpack asks for it, and the player types it in chat within 60 seconds, or `cancel`.
Other players and the server log do not see that message. After five wrong passwords the next try
has to wait 30 seconds, and twice as long after each further one, up to an hour. This counts for the
player and for the backpack. Operators open and unlock a backpack without a password.

Each of the three has a permission that everyone has: `mcbackpack.setpwd`, `mcbackpack.changepwd` and
`mcbackpack.deletepwd`. A player only sees the commands they may use.

---

## 8. Publishing model

Shared publishing configuration (group `io.github.mcvalac`, version, repositories,
credentials, and POM) comes from the convention plugin the root `build.gradle` applies and is inherited by the four published
modules. Consumers add the GitHub Packages registry for `MCValac/mcbackpack` and declare
`mcbackpack-api`, `mcbackpack-common`, and `mcbackpack-bukkit` as `compileOnly` dependencies — see
[Developer API Usage](api.md) and [Environment Variables](environment.md).
