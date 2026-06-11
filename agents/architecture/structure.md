# Architecture & Technical Standards

## Project Structure

Maintain the sub-module architecture:

- `api`
- `common`
- `platforms` (`papermc`, `spigotmc`, `foliamc`)

Additional rules:

- `api` and `common` must ALWAYS be pure Java and use `CompletableFuture`.
- `api` submodule must contain ONLY interfaces and data models.
- `common` submodule is strictly for getting and setting data from the Database.
- `platforms` submodules are dedicated to handling platform-specific implementations and integrations (PaperMC, SpigotMC, FoliaMC), each producing a shaded plugin jar.
