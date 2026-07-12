# MCBackpack - Minecraft Backpack Framework

MCBackpack is a modular backpack framework for Minecraft servers (PaperMC, SpigotMC, FoliaMC). It provides persistent, password-protectable backpack storage backed by multiple database engines, and publishes its `api`/`common`/`bukkit` modules so other plugins can build features on top of the backpack provider.

## Features

- **Multi-Platform Support**: Native builds for **PaperMC**, **SpigotMC**, and **FoliaMC** from a single codebase, sharing one platform-independent `bukkit` implementation via an `AbstractMCBackpackPlugin` bootstrap and a scheduler abstraction.
- **Robust Database Backends**: Support for **SQLite**, **MySQL**, **PostgreSQL**, **MongoDB**, and a remote **API** backend for persistent storage of backpack data.
- **Built-in Backpack Experience**: The `/bp` command (create, texture, model data, and password subcommands), interaction/GUI listeners, and password protection ship with the plugin.
- **Password Protection**: Per-backpack password hashing (PBKDF2) with set, check, change, and delete operations.
- **MCIdentity Integration**: Soft-depends on [MCIdentity](https://github.com/MCOriax/mcidentity); when present, MCBackpack can read the player's active identity/profession. Works unchanged when MCIdentity is absent.

## Architecture

- `api`: Core interfaces and data models (`IMCBackpackProvider`, `IMCBackpackDB`, `BackpackData`). Pure Java, interfaces and data models only.
- `common`: Platform-independent logic, including the database implementations (SQLite, MySQL, PostgreSQL, MongoDB, API) and the core `MCBackpackProvider`. Pure Java.
- `bukkit`: Shared Bukkit implementation (commands, listeners, managers, tab completer, utilities, the `AbstractMCBackpackPlugin` bootstrap, and the platform scheduler abstraction). Compiles against the plain Spigot API only.
- `platforms`: Platform-specific plugin entrypoints (`papermc`, `spigotmc`, `foliamc`), each extending `AbstractMCBackpackPlugin` with its scheduler and producing a shaded plugin jar.

Only `api`, `common`, and `bukkit` are published to GitHub Packages; the platform modules are distributed as plugin jars.

## Configuration

The plugin generates a `config.yml` to define your database settings:

```yaml
db:
  type: sqlite # Options: sqlite, mysql, postgresql, mongodb, api
  sqlite:
    path: plugins/MCBackpack
  mysql:
    host: localhost
    port: "3306"
    database: mcbackpack
    user: root
    password: mcbackpack
    ssl: "false"
  postgresql:
    host: localhost
    port: "5432"
    database: mcbackpack
    user: postgres
    password: mcbackpack
    ssl: "false"
  mongodb:
    uri: "mongodb://localhost:27017"
    database: mcbackpack
```

The SQLite and MySQL JDBC drivers ship with the server; the PostgreSQL driver and MongoDB client are declared in each platform's `plugin.yml` `libraries` block and downloaded at runtime.

## Developer API

MCBackpack exposes its provider and data layer to other plugins through the published `api`, `common`, and `bukkit` artifacts. See [`wiki/api.md`](wiki/api.md) for dependency import, provider usage, and the MCIdentity integration guide.

## Requirements

- **Build**: JDK 25 (the Gradle toolchain provisions it) and Gradle (the bundled wrapper targets 9.5.0).
- **Runtime**: A SpigotMC, PaperMC, or FoliaMC server on a compatible Minecraft version (`api-version: '1.20'` or newer).
- **Optional**: [MCIdentity](https://github.com/MCOriax/mcidentity) installed alongside MCBackpack to enable identity-aware integration (soft dependency).
- **External database (optional)**: A reachable MySQL, PostgreSQL, or MongoDB deployment when using those backends; SQLite requires no setup.

## License

Copyright (c) 2026 MCValac. All rights reserved.
Please see the [`LICENSE`](https://github.com/MCValac/mcbackpack/blob/master/LICENSE) file for more details regarding usage and distribution.
