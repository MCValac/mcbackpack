---
name: PaperMC Concurrency
description: Which scheduler runs on PaperMC and SpigotMC and how it runs work.
tags:
  - agents/domain
  - area/platforms
related:
  - "[[foliamc-concurrency]]"
  - "[[module-layout]]"
source-paths:
  - bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/scheduler/
updated: 2026-12-22
---

# PaperMC Concurrency

- On a non-Folia server the engine returns `BukkitPlatformScheduler` from
  `createScheduler()`.
- `BukkitPlatformScheduler` runs entity work with `runTask` on the main thread and
  async work with `runTaskAsynchronously`.
- Database and central server calls stay off the main thread. Go back to the main
  thread only to touch a thread-unsafe Bukkit API.
