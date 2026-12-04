---
name: FoliaMC Concurrency
description: Which scheduler the FoliaMC module installs and how it runs work on Folia.
tags:
  - agents/domain
  - area/platforms
related:
  - "[[papermc-concurrency]]"
  - "[[module-layout]]"
source-paths:
  - platforms/foliamc/
updated: 2026-12-04
---

# FoliaMC Concurrency

- Folia has no single main thread and no Bukkit scheduler.
- The FoliaMC entry point, and the engine on a Folia server, return
  `FoliaPlatformScheduler` from `createScheduler()`.
- `FoliaPlatformScheduler` runs entity work on the entity's own scheduler
  (`entity.getScheduler().run`) and async work on the global async scheduler.
- Code in `bukkit` that touches a player or an inventory goes through
  `Schedulers.runForEntity`, so it runs on the right region on Folia.
- Player messages are sent from the shared `bukkit` module with `ChatColor`, so this
  module sends none of its own.
