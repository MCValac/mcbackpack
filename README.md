# MCBackpack - Minecraft Backpack Framework

MCBackpack is a modular backpack framework for Minecraft servers (PaperMC, SpigotMC, FoliaMC). It provides persistent, password-protectable backpack storage backed by multiple database engines, and a flexible extension system so other plugins can build features on top of the backpack provider.

## Features

- **Multi-Platform Support**: Native builds for **PaperMC**, **SpigotMC**, and **FoliaMC** from a single codebase.
- **Robust Database Backends**: Support for **SQLite**, **MySQL**, and a remote **API** backend for persistent storage of backpack data.
- **Password Protection**: Per-backpack password hashing with set, check, change, and delete operations.
- **Modular Extension System**: Powered by [MCExtension](https://github.com/MCEngine/mcextension), allowing external plugins to register custom behaviour and commands.

## Architecture

- `api`: Core interfaces and data models (`IMCBackpackProvider`, `IMCBackpackDB`, `BackpackData`).
- `common`: Platform-independent logic, including the database implementations (SQLite, MySQL, API) and the core `MCBackpackProvider`.
- `platforms`: Platform-specific plugin entrypoints (`papermc`, `spigotmc`, `foliamc`) that host the provider and manage extensions.

## Getting Started

MCBackpack acts as a service provider. To add in-game behaviour, install extensions that consume the `MCBackpackProvider` API.

### Configuration

The plugin generates a `config.yml` to define your database settings:

```yaml
db:
  type: sqlite # Options: sqlite, mysql, api
  sqlite:
    path: plugins/MCBackpack
  mysql:
    host: localhost
    port: "3306"
    database: mcbackpack
    user: root
    password: mcbackpack
    ssl: "false"
```

## Creating Extensions

Developers can extend MCBackpack through the MCExtension system. An example extension is maintained at [`MCValac/extension-core`](https://github.com/MCValac/extension-core).

## License

Copyright (c) 2026 MCValac. All rights reserved.
Please see the [`LICENSE`](https://github.com/MCValac/mcbackpack/blob/master/LICENSE) file for more details regarding usage and distribution.
