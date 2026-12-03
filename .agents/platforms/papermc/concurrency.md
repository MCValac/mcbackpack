---
name: PaperMC Concurrency
description: Which scheduler the mcbackpack PaperMC and SpigotMC modules install and how it runs work
---

# PaperMC Concurrency

- The PaperMC and SpigotMC entry points both return `BukkitPlatformScheduler` from
  `createScheduler()`. The engine does the same on a non-Folia server.
- `BukkitPlatformScheduler` runs entity work with `runTask` on the main thread and
  async work with `runTaskAsynchronously`.
- Database and central server calls stay off the main thread. Go back to the main
  thread only to touch a thread-unsafe Bukkit API.
- Player messages are sent from the shared `bukkit` module with `ChatColor`, so this
  module sends none of its own.
