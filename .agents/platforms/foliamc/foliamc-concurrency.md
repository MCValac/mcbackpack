---
name: FoliaMC Concurrency
description: Which scheduler runs on FoliaMC and how it runs work on Folia.
tags:
  - agents/domain
  - area/platforms
related:
  - "[[papermc-concurrency]]"
  - "[[module-layout]]"
source-paths:
  - platforms/engine/src/main/java/
updated: 2026-12-22
---

# FoliaMC Concurrency

- Folia has no single main thread and no Bukkit scheduler.
- On a Folia server the engine returns `FoliaPlatformScheduler` from `createScheduler()`.
- `FoliaPlatformScheduler` runs entity work on the entity's own scheduler
  (`entity.getScheduler().run`) and async work on the global async scheduler.
- Code in `bukkit` that touches a player or an inventory goes through
  `Schedulers.runForEntity`, so it runs on the right region on Folia.
