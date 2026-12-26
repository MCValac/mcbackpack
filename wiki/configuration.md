# Configuration

[← Back to README](../README.md)

MCBackpack has no `config.yml`. MCLibs keeps the settings of every plugin in one database, and all servers that
share this database have the same settings. Without any setup, MCBackpack runs on the defaults below.

There are two ways to change a setting:

* **Ask the AI:** `/bp chat` or `/bp ask <text>`, such as "keep the backpacks in PostgreSQL". This needs MCAgents and
  MCAgentsChat, and the node `mcbackpack.settings`, which operators have. The AI never gets a password, token or key:
  you type it in the chat when you are asked, and it goes straight into the database, encrypted.
* **By command:** `/mclibs settings set MCBackpack <setting> <value>`, in the game or in the console, for operators. `/mclibs settings get
  MCBackpack` shows every setting. A password, token or key is set with `/mclibs settings secret MCBackpack <setting>`: you type it
  after the command, when you are asked.

A change counts after a restart. [Settings of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/settings.md)
explains how servers share settings, the key file, and settings of one server only.

When MCLibs uses a shared database that MCBackpack supports, MCBackpack keeps its data there too. Set `database.type` only when MCBackpack should use
another one.

**Contents**

1. [Choosing a storage backend (`database.type`)](#1-choosing-a-storage-backend-databasetype)
2. [SQLite (default)](#2-sqlite-default)
3. [MySQL / MariaDB](#3-mysql--mariadb)
4. [PostgreSQL](#4-postgresql)
5. [MongoDB](#5-mongodb)
6. [Central REST server](#6-central-rest-server)
7. [All settings and their defaults](#7-all-settings-and-their-defaults)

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
    ssl: false
```

The connection is encrypted when the database server can. Set `ssl: true` to also refuse a server
without a valid certificate for the host. Use it for a database on another machine.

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
    ssl: false
```

`ssl` works as for MySQL.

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

It must be **newer than version 1.0.0**: MCBackpack locks open backpacks on it. On an older one
no backpack can be opened.

```yaml
database:
  type: central

central_server:
  # Base URL of the central server (no trailing slash). https, or http only to this machine.
  url: "https://server.com"
  # A key of the central server. Recommended: an issued key (mcc_...), one per game server
  token: ""
  # HTTP request timeout in seconds
  timeout_seconds: 10
```

- **`url`** — the central server's base URL, with no trailing slash. All requests are made
  under `<url>/api/mcbackpack`.
- **`token`** — a key of the central server. Use an issued key (`mcc_...`), one per game server,
  with only the scope `mcbackpack`: it signs every request, and the key itself never travels. The
  master key (`MCCENTRAL_SERVER_API_KEY`) also works, but opens the data of every plugin.
  MCBackpack does not start while `url` or `token` is empty, or while `url` is an `http` address
  of another machine.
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

## 7. All settings and their defaults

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
    ssl: false
  postgresql:
    host: "localhost"
    port: 5432
    database: "mcbackpack"
    username: "postgres"
    password: "password"
    ssl: false
  mongodb:
    uri: "mongodb://localhost:27017"
    database: "mcbackpack"

central_server:
  url: "https://server.com"
  token: ""
  timeout_seconds: 10
```
