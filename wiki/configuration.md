# Configuration

[← Back to README](../README.md)

MCBackpack generates a `config.yml` in its plugin data folder
(`plugins/MCBackpack/config.yml`) on first start. This guide documents every option.

**Contents**

1. [The `enable` flag](#1-the-enable-flag)
2. [Choosing a storage backend (`database.type`)](#2-choosing-a-storage-backend-databasetype)
3. [SQLite (default)](#3-sqlite-default)
4. [MySQL / MariaDB](#4-mysql--mariadb)
5. [PostgreSQL](#5-postgresql)
6. [MongoDB](#6-mongodb)
7. [Central REST server](#7-central-rest-server)
8. [Full default `config.yml`](#8-full-default-configyml)

---

## 1. The `enable` flag

```yaml
enable: false
```

`enable` is read **before anything else**. When it is `false`, MCBackpack stays installed
but completely inactive — it registers no database, listeners, or commands and disables
itself immediately. Set it to `true` to activate the plugin.

> Startup workflow: MCBackpack writes the default `config.yml`, then checks `enable`, and
> only continues booting when it is `true`.

---

## 2. Choosing a storage backend (`database.type`)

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
| `central` | MCBackpack central REST server | `central_server` |

The SQLite and MySQL JDBC drivers ship with the server; the PostgreSQL driver and MongoDB
client are declared in the `libraries` block of `plugin.yml` and downloaded at
runtime.

---

## 3. SQLite (default)

Zero-configuration local file storage. The file is created inside the plugin data folder.

```yaml
database:
  type: sqlite
  sqlite:
    # File name inside the plugin data folder
    file: "mcbackpack.db"
```

---

## 4. MySQL / MariaDB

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

## 5. PostgreSQL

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

## 6. MongoDB

```yaml
database:
  type: mongodb
  mongodb:
    uri: "mongodb://localhost:27017"
    database: "mcbackpack"
```

---

## 7. Central REST server

Set `database.type: central` to store all backpack data in a single
[**MCBackpack central server**](https://github.com/MCValac/server-expressjs) — a REST
deployment shared by every game server on the network, so backpacks stay consistent across
servers instead of each server holding its own database.

```yaml
database:
  type: central

central_server:
  # Base URL of the central server (no trailing slash)
  url: "https://server.com"
  # Bearer token matching the central server SERVER_API_TOKEN value
  token: ""
  # HTTP request timeout in seconds
  timeout_seconds: 10
```

- **`url`** — the central server's base URL, with no trailing slash. All requests are made
  under `<url>/v1/backpacks`.
- **`token`** — the bearer token presented on every request. It must match the central
  server's `SERVER_API_TOKEN` (the read-write server credential). MCBackpack does not start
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

See the central server's own documentation for deployment and API details:
[environment variables](https://github.com/MCValac/server-expressjs/blob/master/wiki/environment.md)
and the [REST API guide](https://github.com/MCValac/server-expressjs/blob/master/wiki/api.md).

---

## 8. Full default `config.yml`

```yaml
enable: false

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
