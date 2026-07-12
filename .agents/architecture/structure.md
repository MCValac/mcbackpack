# Architecture & Technical Standards

## Project Structure

Maintain the sub-module architecture:

- `api`
- `common`
- `bukkit`
- `platforms` (`papermc`, `spigotmc`, `foliamc`)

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
- `platforms` submodules are dedicated to handling platform-specific implementations and
  integrations (PaperMC, SpigotMC, FoliaMC), each extending `AbstractMCBackpackPlugin`
  with a concrete entry point and its platform scheduler, and producing a shaded plugin jar.

## Publishing

Only `api`, `common`, and `bukkit` are published to GitHub Packages; the platform modules are
distributed as plugin jars. Shared publishing configuration (group, version, repositories,
credentials, POM) lives in the root `build.gradle` and is inherited by those three modules.
