# MCBackpack - Minecraft Backpack Framework

## Project Overview

* **Platform:** [github.com](https://github.com)
* **Organization:** [MCValac](https://github.com/MCValac)
* **Repository:** [mcbackpack](https://github.com/MCValac/mcbackpack)

MCBackpack is a modular backpack framework for Minecraft servers (PaperMC, SpigotMC, FoliaMC). It provides persistent, password-protectable backpack storage backed by multiple database engines, and publishes its `api`/`common`/`bukkit` modules so other plugins can build features on top of the backpack provider.

## Features

- **Multi-Platform Support**: A single universal jar runs on **PaperMC**, **SpigotMC**, and **FoliaMC**, detecting the server at enable time and installing the matching scheduler. Built from a single codebase sharing one platform-independent `bukkit` implementation via an `AbstractMCBackpackPlugin` bootstrap and a scheduler abstraction.
- **Robust Database Backends**: Support for **SQLite**, **MySQL**, **PostgreSQL**, **MongoDB**, and a **Central** REST server backend for persistent storage of backpack data.
- **Built-in Backpack Experience**: The `/bp` command (create, texture, model data, and password subcommands), interaction/GUI listeners, and password protection ship with the plugin.
- **Password Protection**: Per-backpack password hashing (PBKDF2) with set, check, change, and delete operations.
- **Account Owners**: Every backpack records its owner as `account_type` + `account_uuid`, registered in the `accounts` table shared with MCMultiverse, MCRealm and the other account-keyed plugins.
- **MCAgents Tools**: Soft-depends on [MCAgents](https://github.com/MCPaimon/mcagents); when present, a player's agent can list their own backpacks and read the one in their hand. See [`wiki/tools.md`](wiki/tools.md).
- **MCIdentity Integration**: Soft-depends on [MCIdentity](https://github.com/MCOriax/mcidentity) to read the profession a player is wearing. Backpacks always belong to the player account, whatever profession is worn.

## Architecture

- `api`: Core interfaces and data models (`IMCBackpackProvider`, `IMCBackpackDB`, `BackpackData`). Pure Java, interfaces and data models only.
- `tools`: The MCAgents AI tools and the reflective adapter that registers them. Pure Java.
- `common`: Platform-independent logic, including the database implementations (SQLite, MySQL, PostgreSQL, MongoDB, Central) and the core `MCBackpackProvider`. Pure Java.
- `bukkit`: Shared Bukkit implementation (commands, listeners, managers, tab completer, utilities, the `AbstractMCBackpackPlugin` bootstrap, and the platform scheduler abstraction). Compiles against the plain Spigot API only.
- `platforms`: Platform-specific plugin entrypoints (`papermc`, `spigotmc`, `foliamc`), each extending `AbstractMCBackpackPlugin` with its scheduler and producing a thin jar, plus `engine` — the universal "central loader" that detects the running server (SpigotMC, PaperMC, or Folia) at enable time, installs the matching scheduler, and bundles the thin platform jars into a single universal plugin jar.

Only `api`, `common`, `tools`, and `bukkit` are published to GitHub Packages; the platform modules build thin jars that the `engine` module bundles into the single universal plugin jar distributed to server owners.

## Configuration

MCBackpack generates a `config.yml` with an `enable` flag (read first — the plugin stays
inactive until it is `true`), a `database` backend selector (SQLite, MySQL, PostgreSQL,
MongoDB, or Central), and a `central_server` block. See [`wiki/configuration.md`](wiki/configuration.md)
for every option and the full default file.

## Developer API

MCBackpack exposes its provider and data layer to other plugins through the published `api`, `common`, and `bukkit` artifacts. See [`wiki/api.md`](wiki/api.md) for dependency import, provider usage, and the MCIdentity profession guide.

## Requirements

- **Build**: JDK 25 (the Gradle toolchain provisions it), Gradle (the bundled wrapper targets 9.5.0), and a GitHub token with `read:packages` to resolve the shared [`io.github.mcengine.build-logic`](https://github.com/MCEngine/gradle-plugin) convention plugin. The build compiles against Minecraft 26.3.
- **Runtime**: A SpigotMC, PaperMC, or FoliaMC server on a compatible Minecraft version (`api-version: '1.20'` or newer).
- **Optional**: [MCIdentity](https://github.com/MCOriax/mcidentity) installed alongside MCBackpack to read the worn profession, and [MCAgents](https://github.com/MCPaimon/mcagents) to register the AI tools (both soft dependencies).
- **External database (optional)**: A reachable MySQL, PostgreSQL, or MongoDB deployment when using those backends; SQLite requires no setup.

## License

Copyright (c) 2026 MCValac. All rights reserved.
Please see the [`LICENSE`](https://github.com/MCValac/mcbackpack/blob/master/LICENSE) file for more details regarding usage and distribution.
