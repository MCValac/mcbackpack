# System Architecture

[← Back to README](../README.md)

This document describes how MCBackpack is structured internally: its Gradle multi module
layout, the responsibilities of each layer, the data access model, the threading and scheduler
abstraction, and the flow of a typical backpack operation. For the consumer facing API see
[Developer API Usage](api.md); for runtime options see [Configuration](configuration.md).

**Contents**

1. [Architectural style](#1-architectural-style)
2. [Module map](#2-module-map)
3. [Module responsibilities](#3-module-responsibilities)
4. [Data layer and backends](#4-data-layer-and-backends)
5. [Provider lifecycle](#5-provider-lifecycle)
6. [Threading and the scheduler abstraction](#6-threading-and-the-scheduler-abstraction)
7. [Data flow: opening a backpack](#7-data-flow-opening-a-backpack)
8. [Publishing model](#8-publishing-model)

---

## 1. Architectural style

MCBackpack is a **layered Gradle multi module** project. A single codebase produces one
universal plugin jar — the `engine` central loader — by isolating platform independent logic
from platform specific entry points:

- The **contract** and **data** layers (`api`, `common`) are pure Java with no Bukkit
  dependency.
- The **shared implementation** layer (`bukkit`) compiles against the plain Spigot API only.
- The **platform** layer (`platforms/{spigotmc,papermc,foliamc}`) supplies the concrete plugin
  entry point and its scheduler, each producing a thin jar.
- The **engine** layer (`platforms/engine`) shades the shared modules once, bundles the thin
  platform jars, detects the running server at enable time, and installs the matching
  scheduler. It builds the single universal jar — the only distributed artifact.

This keeps the business logic testable and reusable, and confines platform differences to a
thin scheduler seam.

---

## 2. Module map

```mermaid
graph TD
    api["api<br/>(interfaces & models)"]
    common["common<br/>(providers & DB backends)"]
    tools["tools<br/>(MCAgents AI tools)"]
    bukkit["bukkit<br/>(shared Bukkit implementation)"]
    paper["platforms/papermc"]
    spigot["platforms/spigotmc"]
    folia["platforms/foliamc"]
    engine["platforms/engine<br/>(universal central loader)"]

    common --> api
    bukkit --> common
    bukkit --> api
    bukkit --> tools
    paper --> bukkit
    spigot --> bukkit
    folia --> bukkit
    engine --> paper
    engine --> spigot
    engine --> folia
    engine --> tools
```

Only `api`, `common`, `tools`, and `bukkit` are published to GitHub Packages. The three `platforms`
platform modules build thin jars that the `engine` module shades and bundles into the single
universal plugin jar — the only artifact distributed to server owners.

---

## 3. Module responsibilities

### api

Core interfaces and data models only — `IMCBackpackProvider`, `IMCBackpackDB`, and the
immutable `BackpackData` snapshot. Pure Java, no implementation. Every asynchronous operation
is expressed as a `CompletableFuture`.

### common

Platform independent logic: the core `MCBackpackProvider` plus every database implementation
under `common.db.*` (SQLite, MySQL, PostgreSQL, MongoDB) and the Central REST client under
`common.central`. Pure Java, strictly responsible for getting and setting data.

### tools

The MCAgents AI tools (`mcbackpack_list_my_backpacks`, `mcbackpack_get_held_backpack`) and
the reflective `MCAgentsToolAdapter` that exposes them as MCAgents `AITool`s. Pure Java: it
reads backpacks through `BackpackToolPort`, which `bukkit` implements. See
[MCAgents AI Tools](tools.md).

### bukkit

The shared, platform independent Bukkit implementation: commands (the `/bp` command tree),
listeners (interaction/GUI), managers, the tab completer, utilities
(`InventorySerialization`, `SkullTextures`), the optional MCIdentity profession helper, the
`AbstractMCBackpackPlugin` bootstrap, and the scheduler abstraction. It compiles against
`compileOnly 'org.spigotmc:spigot-api'` and never references Paper or Folia specific APIs.
The MCIdentity and MCAgents integrations are likewise reflective (`MCIdentityBridge`,
`agents.MCAgentsBridge`), so this module has no compile dependency on either plugin. It
takes `tools` as `compileOnly`; the engine bundles it.

### platforms

`papermc`, `spigotmc`, and `foliamc` each extend `AbstractMCBackpackPlugin` with a concrete
entry point and a platform `PlatformScheduler`, producing a thin jar (only their own classes).
The FoliaMC module supplies a region aware scheduler.

### engine

`platforms/engine` is the universal "central loader". Its `MCBackpackEnginePlugin` extends
`AbstractMCBackpackPlugin`, detects the running server at enable time via reflection
(`FOLIA`/`PAPER`/`SPIGOT`), and installs the matching `PlatformScheduler`. It shades
`api`/`common`/`tools`/`bukkit` exactly once and bundles the thin platform jars, producing the single
universal jar distributed to server owners. It compiles against the Folia API only — the
superset that provides every Bukkit/Paper/Folia type the bundled schedulers reference.

---

## 4. Data layer and backends

All persistence sits behind the `IMCBackpackDB` contract, so the active backend is an
implementation detail selected at startup by `database.type` in `config.yml`:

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
player UUID (see `common.account.PlayerAccounts`). MCIdentity gives each player one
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

The primary key is `(account_type, account_uuid)`. The `CREATE TABLE IF NOT EXISTS`
statement of each dialect is `common/src/main/resources/schema/accounts/{dialect}.sql`,
byte-identical to the copy in every plugin that shares the table, and
`SharedAccountsTest` pins its SHA-256. Whichever plugin starts first creates the table;
`plugin.yml` soft depends on MCMultiverse and MCRealm so that, when installed, they start
first.

`mcbackpacks` declares `FOREIGN KEY (account_type, account_uuid) REFERENCES accounts
(account_type, account_uuid)`, and `common.db.sql.BackpackAccountColumns` inserts the owner
into `accounts` if it is missing, in the same connection, before it creates or claims a
backpack for it. SQLite connections turn `PRAGMA foreign_keys` on, and the PostgreSQL URL
sets `stringtype=unspecified` so a bound account UUID string fills a `UUID` column. MongoDB
registers owners the same way in an `accounts` collection with the same four fields and a
unique index over the pair. The central backend leaves accounts to the server.
MCBackpack never creates `account_property`, which belongs to MCMultiverse and MCRealm.

The central backend sends the owner on `POST /v1/backpacks`, claims with
`PUT /v1/backpacks/{uuid}/owner`, and lists with
`GET /v1/accounts/{type}/{uuid}/backpacks?limit=`. A central server without those routes
answers 404, which MCBackpack reads as "nothing claimed" and "no backpacks".

---

## 5. Provider lifecycle

`MCBackpackProvider` is a singleton created by the plugin once its configured database comes
up. Consumers retrieve it through the static `MCBackpackProvider.getProvider()` accessor,
which returns `null` until the database is ready. `AbstractMCBackpackPlugin` wires the
database, provider, listeners, and the `/bp` command at enable, and the provider's `close()`
shuts down the underlying connection at disable.

For the `central` backend the provider additionally probes the server's unauthenticated
`/health` endpoint, retrying every 10 seconds while the server is unreachable. During an
outage players cannot open backpacks and are told to try again shortly; opening resumes
automatically once the server responds.

---

## 6. Threading and the scheduler abstraction

Every provider operation returns a `CompletableFuture` and completes on an asynchronous
thread. Thread confined Bukkit calls (inventories, entities) must be executed back on the
server thread. To stay correct across platforms, shared code never touches the Bukkit
scheduler directly — it goes through `bukkit.scheduler.Schedulers`
(`runForEntity`, `runAsync`, `runAsyncAtFixedRate`), which each platform module backs with its
own `PlatformScheduler`. On Folia this maps to the region/global schedulers; on Spigot and
Paper it maps to the classic Bukkit scheduler.

---

## 7. Data flow: opening a backpack

```mermaid
sequenceDiagram
    participant Player
    participant Cmd as /bp (bukkit)
    participant Provider as MCBackpackProvider (common)
    participant DB as IMCBackpackDB backend
    participant Sched as Schedulers

    Player->>Cmd: run /bp or interact
    Cmd->>Provider: open(uuid, playerUuid)
    Provider->>DB: async read
    DB-->>Provider: BackpackData (or null)
    Provider-->>Cmd: CompletableFuture completes (async thread)
    Cmd->>Sched: runForEntity(player, ...)
    Sched-->>Player: open GUI on the server/region thread
```

Writes (`save`, `setTexture`, `setPwd`, `changePwd`, `deletePwd`) follow the same pattern: the
provider performs the I/O asynchronously and the caller hops back to the server thread before
touching any Bukkit API.

---

## 8. Publishing model

Shared publishing configuration (group `io.github.mcvalac`, version, repositories,
credentials, and POM) lives in the root `build.gradle` and is inherited by the three published
modules. Consumers add the GitHub Packages registry for `MCValac/mcbackpack` and declare
`mcbackpack-api`, `mcbackpack-common`, and `mcbackpack-bukkit` as `compileOnly` dependencies — see
[Developer API Usage](api.md) and [Environment Variables](environment.md).
