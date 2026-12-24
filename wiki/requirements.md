# Requirements

[← Back to README](../README.md)

This document lists what MCBackpack needs to build and run, and the functional and
non functional requirements the framework is designed to satisfy. For runtime configuration
see [Configuration](configuration.md); for build and publishing variables see
[Environment Variables](environment.md).

**Contents**

1. [Build requirements](#1-build-requirements)
2. [Runtime requirements](#2-runtime-requirements)
3. [Optional dependencies](#3-optional-dependencies)
4. [Database backend requirements](#4-database-backend-requirements)
5. [Functional requirements](#5-functional-requirements)
6. [Non functional requirements](#6-non-functional-requirements)

---

## 1. Build requirements

| Requirement | Version | Notes |
|---|---|---|
| JDK | 25 | The Gradle toolchain provisions it automatically. |
| Gradle | 9.5.0 | Use the bundled wrapper (`./gradlew`); no local install needed. |
| GitHub Packages access | — | Needed to read the MCLibs libraries and to publish. See [Environment Variables](environment.md). |

The build compiles against Minecraft 26.3 (`spigot-api` 26.3) and the
[MCLibs](https://github.com/MCEngine/plugin-libs) 0.1.0 libraries. The shared build logic (Java 25
toolchain, UTF-8, GitHub Packages publishing, Shadow) comes from the
[`io.github.mcengine.build-logic`](https://github.com/MCEngine/gradle-plugin) 0.3.0
convention plugin, from the Gradle Plugin Portal. The build reads the `GITHUB_ACTOR` and
`GITHUB_TOKEN` environment variables; the token needs `read:packages`, and
`write:packages` to publish.

---

## 2. Runtime requirements

| Requirement | Version | Notes |
|---|---|---|
| Server platform | SpigotMC, PaperMC, or FoliaMC | A single universal plugin jar runs on all three. |
| [MCLibs](https://github.com/MCEngine/plugin-libs) | 0.1.0 or newer | A required plugin. The server does not load MCBackpack without it. |
| Minecraft | `api-version: '1.20'` or newer | Declared in the engine `plugin.yml`. |
| Java runtime | Matching the target server | The server must run a Java version compatible with the compiled plugin. |

MCBackpack ships inactive: the `enable` flag in `config.yml` is read before anything else and
must be set to `true` for the plugin to register its database, listeners, and commands.

---

## 3. Optional dependencies

- **[MCIdentity](https://github.com/MCOriax/mcidentity)** — a soft dependency. When present,
  MCBackpack can read the profession a player is wearing; backpacks belong to the player
  (`account_type = player`) either way. It is declared `softdepend` in the engine `plugin.yml` and appears nowhere in the
  build: `MCIdentityBridge` resolves it reflectively through the MCIdentity plugin's own
  classloader and takes the provider from Bukkit's services manager. It needs MCIdentity 7.0.0
  or newer when MCIdentity is installed.
- **[MCAgents](https://github.com/MCPaimon/mcagents)** — a soft dependency. When present,
  MCBackpack registers its read-only AI tools (see [MCAgents AI Tools](tools.md)); when absent,
  it registers nothing. The tools need an MCAgents version that registers the MCLibs
  `AgentService`; an older one is ignored.
- **MCMultiverse** and **MCRealm** — soft dependencies with no code binding. Each creates the
  shared `accounts` table, so when either is installed it loads first and MCBackpack finds the
  table there; when neither is, MCBackpack creates the table itself.

---

## 4. Database backend requirements

The active backend is selected by `database.type` in `config.yml`. Each backend has its own
prerequisites:

| Backend | External service required | Driver source |
|---|---|---|
| SQLite (default) | None — a local file is created in the plugin data folder. | Bundled with the server. |
| MySQL / MariaDB | A reachable MySQL or MariaDB server. | JDBC driver bundled with the server. |
| PostgreSQL | A reachable PostgreSQL server. | Declared in `plugin.yml` `libraries`, downloaded at runtime. |
| MongoDB | A reachable MongoDB deployment. | Declared in `plugin.yml` `libraries`, downloaded at runtime. |
| Central | A reachable [MCBackpack central server](https://github.com/MCValac/server-expressjs) over HTTP. | Built-in REST client. |

See [Configuration](configuration.md) for the full option list of each backend.

---

## 5. Functional requirements

MCBackpack is expected to:

- Provide persistent backpack storage keyed by a canonical backpack UUID, holding a slot size
  (`1`–`108`, default `27`), a head texture, serialized inventory contents, and optional
  password protection.
- Expose the built in backpack experience through the `/bp` command (create, texture, model
  data, and password subcommands) and the interaction/GUI listeners.
- Hash every backpack password with PBKDF2 and never store or return the raw value, supporting
  set, check, change, and delete operations.
- Support all five storage backends behind one `IMCBackpackDB` contract, switchable purely
  through configuration without code changes.
- Run on SpigotMC, PaperMC, and FoliaMC from a single jar, with the scheduler MCLibs picks
  for the server.
- Publish the `api`, `common`, and `bukkit` modules so other plugins can build on the backpack
  provider (see [Developer API Usage](api.md)).

---

## 6. Non functional requirements

- **Concurrency:** Every provider operation returns a `CompletableFuture` and completes on an
  asynchronous thread; thread confined Bukkit calls must hop back to the server (or region)
  thread. On Folia the region aware scheduler is used.
- **Availability (Central backend):** When `database.type: central`, the plugin probes the
  server's `/health` endpoint and retries every 10 seconds while it is unreachable. Players
  cannot open backpacks during an outage and resume automatically once the server responds.
- **Security:** Passwords are never stored in plaintext; remote backends never return the
  stored hash. Credentials for GitHub Packages are read from the environment and never
  hard coded.
- **Portability:** The `api` and `common` modules stay pure Java; `bukkit` compiles against the
  plain Spigot API and MCLibs and never references Paper or Folia specific APIs directly.
