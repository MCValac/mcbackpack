---
name: PaperMC Concurrency
description: Which scheduler the PaperMC and SpigotMC modules install and how it runs work.
tags:
  - agents/domain
  - area/platforms
related:
  - "[[foliamc-concurrency]]"
  - "[[module-layout]]"
source-paths:
  - platforms/papermc/
  - platforms/spigotmc/
updated: 2026-12-04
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
