# MCBackpack - Minecraft Backpack Framework

## Project Overview

* **Platform:** [github.com](https://github.com)
* **Organization:** [MCValac](https://github.com/MCValac)
* **Repository:** [mcbackpack](https://github.com/MCValac/mcbackpack)

MCBackpack is a modular backpack framework for Minecraft servers (PaperMC, SpigotMC, FoliaMC). It provides persistent, password-protectable backpack storage backed by multiple database engines, and publishes its `api`/`common`/`bukkit` modules so other plugins can build features on top of the backpack provider.

## Features

- **Multi-Platform Support**: A single universal jar runs on **PaperMC**, **SpigotMC**, and **FoliaMC**, from one plugin class. [MCLibs](https://github.com/MCEngine/mclibs) picks the right scheduler for the server.
- **Robust Database Backends**: Support for **SQLite**, **MySQL**, **PostgreSQL**, **MongoDB**, and the **MCEngine central server** ([`MCEngine/server-axum`](https://github.com/MCEngine/server-axum) newer than 1.0.0) for persistent storage of backpack data.
- **Built-in Backpack Experience**: The `/bp` command (create, texture, model data, and password subcommands), interaction/GUI listeners, and password protection ship with the plugin.
- **Give**: operators and the console give an online player a backpack with `/bp give <player> [size]` (node `mcbackpack.give`).
- **Version Check**: `/bp version check` (node `mcbackpack.version`, operators) compares the running version with the newest `v{version}` tag of this repository. The plugin does the same once after every server start, and writes the result to the server log.
- **Password Protection**: Per-backpack password hashing (PBKDF2) with set, check, change, and delete operations. Passwords are typed in chat, never in a command, and wrong ones are slowed down.
- **Account Owners**: Every backpack records its owner as `account_type` + `account_uuid`, registered in the `accounts` table shared with MCMultiverse, MCRealm and the other account-keyed plugins.
- **MCAgents Tools**: Soft-depends on [MCAgents](https://github.com/MCPaimon/mcagents); when present, a player's agent can list their own backpacks and read the one in their hand. See [`wiki/tools.md`](wiki/tools.md).
- **MCIdentityProfessions Integration**: Soft-depends on [MCIdentityProfessions](https://github.com/MCOriax/mcidentity-professions) to read the profession a player is wearing. Backpacks always belong to the player account, whatever profession is worn.

## Ask the AI

`/bp ask <text>` asks the AI one question, and `/bp chat` starts a conversation. The AI gets only the tools of MCBackpack that you
may use, so an answer costs few tokens. Operators can change settings this way too. It needs MCAgents and MCAgentsChat. See
[Ask the AI](wiki/tools.md#ask-the-ai) and [the settings](wiki/configuration.md).

## Architecture

- `api`: Core interfaces and data models (`IMCBackpackDB`, `BackpackData`). Pure Java, interfaces and data models only.
- `tools`: The AI tools MCAgents runs. Pure Java.
- `common`: Platform-independent logic, including the database implementations (SQLite, MySQL, PostgreSQL, MongoDB, Central) and the core `MCBackpackProvider`. Pure Java.
- `bukkit`: The plugin itself (`MCBackpackLifecycle`, commands, listeners, managers, tab completer, utilities). Compiles against the plain Spigot API and MCLibs.

Only `api`, `common`, `tools`, and `bukkit` are published to GitHub Packages. Server owners install the universal jar.

## Configuration

MCBackpack starts with SQLite and needs no setup. Its settings have a `database` backend selector
(SQLite, MySQL, PostgreSQL, MongoDB, or Central) and a `central_server` block. See [`wiki/configuration.md`](wiki/configuration.md)
for every setting, and how to change one.

## Developer API

MCBackpack exposes its provider, `MCBackpackProvider` (get it from Bukkit's services manager), and data layer to other plugins through the published `api`, `common`, and `bukkit` artifacts. See [`wiki/api.md`](wiki/api.md) for dependency import, provider usage, and the MCIdentityProfessions profession guide.

## Skills

The [`skills/`](skills) folder holds step by step guides for developers of other plugins: create,
list, read and fill backpacks, manage passwords, change textures and claim backpacks.

## Requirements

- **Build**: JDK 25 (the Gradle toolchain provisions it), and Gradle (the bundled wrapper targets 9.9.4). The build compiles against Minecraft 26.4 and needs a GitHub token to read the MCLibs libraries; see [`wiki/environment.md`](wiki/environment.md).
- **Runtime**: A SpigotMC, PaperMC, or FoliaMC server on a compatible Minecraft version (`api-version: '1.20'` or newer).
- **Required plugin**: [MCLibs](https://github.com/MCEngine/mclibs) 0.15.0 or newer. The server does not load MCBackpack without it.
- **Optional**: [MCIdentityProfessions](https://github.com/MCOriax/mcidentity-professions) installed alongside MCBackpack to read the worn profession, and [MCAgents](https://github.com/MCPaimon/mcagents) to register the AI tools (both soft dependencies).
- **External database (optional)**: A reachable MySQL, PostgreSQL, or MongoDB deployment when using those backends; SQLite requires no setup.

## License

MCBackpack is open core. You may use, change and sell it under the
[MCValac Open Core License](LICENSE), which is the MIT License with one added condition: if
you build on it, fork it, distribute it or sell it, say where the original comes from and
link to <https://github.com/MCValac/mcbackpack>.
[Read what this means](https://mcengine.github.io/license/).
