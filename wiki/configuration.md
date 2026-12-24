# Configuration

[← Back to README](../README.md)

MCBackpack generates a `config.yml` in its plugin data folder
(`plugins/MCBackpack/config.yml`) on first start. This guide documents every option.

**Contents**

1. [Choosing a storage backend (`database.type`)](#1-choosing-a-storage-backend-databasetype)
2. [SQLite (default)](#2-sqlite-default)
3. [MySQL / MariaDB](#3-mysql--mariadb)
4. [PostgreSQL](#4-postgresql)
5. [MongoDB](#5-mongodb)
6. [Central REST server](#6-central-rest-server)
7. [Full default `config.yml`](#7-full-default-configyml)

---

## 1. Choosing a storage backend (`database.type`)

```yaml
database:
  type: sqlite
```

`database.type` selects where backpack data is stored. Accepted values:

| `type` | Backend | Configuration block |
|---|---|---|
| `sqlite` (default) | Local SQLite file | `database.sqlite` |
| `mysql` (or `mariadb`) | External MySQL/MariaDB | `database.mysql` |
| `postgresql` (or `postgres`) | External PostgreSQL | `database.postgresql` |
| `mongodb` (or `mongo`) | External MongoDB | `database.mongodb` |
| `central` | MCEngine central server | `central_server` |

The SQLite and MySQL JDBC drivers ship with the server; the PostgreSQL driver and MongoDB
client come with MCLibs, and the server downloads them on the first start.

---

## 2. SQLite (default)

Zero-configuration local file storage. The file is created inside the plugin data folder.

```yaml
database:
  type: sqlite
  sqlite:
    # File name inside the plugin data folder
    file: "mcbackpack.db"
```

---

## 3. MySQL / MariaDB

```yaml
database:
  type: mysql
  mysql:
    host: "localhost"
    port: 3306
    database: "mcbackpack"
    username: "root"
    password: "password"
```

---

## 4. PostgreSQL

```yaml
database:
  type: postgresql
  postgresql:
    host: "localhost"
    port: 5432
    database: "mcbackpack"
    username: "postgres"
    password: "password"
```

---

## 5. MongoDB

```yaml
database:
  type: mongodb
  mongodb:
    uri: "mongodb://localhost:27017"
    database: "mcbackpack"
```

---

## 6. Central REST server

Set `database.type: central` to store all backpack data in a single
[**MCEngine central server**](https://github.com/MCEngine/server-axum), a REST
deployment shared by every game server on the network, so backpacks stay consistent across
servers instead of each server holding its own database.

It must be version **1.0.0 or newer**. An older central server does not know MCBackpack: it
answers every request with 404, so no backpack can be created or opened.

```yaml
database:
  type: central

central_server:
  # Base URL of the central server (no trailing slash)
  url: "https://server.com"
  # Bearer token matching the central server MCCENTRAL_SERVER_API_KEY value
  token: ""
  # HTTP request timeout in seconds
  timeout_seconds: 10
```

- **`url`** — the central server's base URL, with no trailing slash. All requests are made
  under `<url>/api/mcbackpack`.
- **`token`** — the bearer token presented on every request. It must match the central
  server's `MCCENTRAL_SERVER_API_KEY`. MCBackpack does not start
  the `central` backend while `url` or `token` is empty.
- **`timeout_seconds`** — per-request HTTP timeout. Requests that exceed it fail safely
  without breaking gameplay.

### Availability and cold-boot handling

Because the central server can be cold-booting or briefly offline, MCBackpack continuously
probes its unauthenticated `/health` endpoint. On startup — and whenever the server becomes
unreachable — the plugin retries every **10 seconds** until the server responds again.

While the central server is unreachable, players **cannot open their backpacks**; they are
told the server is unavailable and to try again shortly. Opening resumes automatically as
soon as the server is reachable again. This applies only to `database.type: central`; the
local database backends are always available.

How to run the central server is described in
[its repository](https://github.com/MCEngine/server-axum).

---

## 7. Full default `config.yml`

```yaml
database:
  type: sqlite
  sqlite:
    file: "mcbackpack.db"
  mysql:
    host: "localhost"
    port: 3306
    database: "mcbackpack"
    username: "root"
    password: "password"
  postgresql:
    host: "localhost"
    port: 5432
    database: "mcbackpack"
    username: "postgres"
    password: "password"
  mongodb:
    uri: "mongodb://localhost:27017"
    database: "mcbackpack"

central_server:
  url: "https://server.com"
  token: ""
  timeout_seconds: 10
```
