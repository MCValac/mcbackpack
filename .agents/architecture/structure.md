# Architecture & Technical Standards

## Project Structure

Maintain the sub-module architecture:

- `api`
- `common`
- `bukkit`
- `platforms` (`papermc`, `spigotmc`, `foliamc`, `engine`)

Additional rules:

- `api` and `common` must ALWAYS be pure Java and use `CompletableFuture`.
- `api` submodule must contain ONLY interfaces and data models.
- `common` submodule is strictly for getting and setting data from the Database
  (SQLite, MySQL, PostgreSQL, MongoDB, and the remote HTTP API backend).
- `bukkit` submodule holds the shared, platform-independent Bukkit implementation:
  commands, listeners, managers, GUI/inventory logic, utilities, the
  `AbstractMCBackpackPlugin` bootstrap, and the platform-agnostic scheduler
  abstraction. It compiles against `compileOnly 'org.spigotmc:spigot-api'` and never
  references Paper- or Folia-specific APIs directly.
- `platforms` submodules `papermc`, `spigotmc`, and `foliamc` handle platform-specific
  implementations and integrations, each extending `AbstractMCBackpackPlugin` with a concrete
  entry point and its platform scheduler, and producing a thin jar (only their own classes).
- `platforms:engine` is the universal "central loader": it shades `api`/`common`/`bukkit`
  exactly once, bundles the thin platform jars, detects the running server at enable time, and
  installs the matching scheduler. It builds the single universal plugin jar — the only
  distributed artifact — and compiles against the Folia API only.

## Publishing

Only `api`, `common`, and `bukkit` are published to GitHub Packages; the platform modules build
thin jars that the `engine` module bundles into the single universal plugin jar distributed to
server owners. Shared publishing configuration (group, version, repositories, credentials, POM)
lives in the root `build.gradle` and is inherited by those three published modules.
