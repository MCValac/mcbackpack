---
name: Platform Scheduling
description: Which thread MCBackpack code runs on, on SpigotMC, PaperMC and FoliaMC, and how it gets there.
tags:
  - agents/domain
  - area/platforms
related:
  - "[[module-layout]]"
  - "[[0005-shared-code-from-mclibs]]"
source-paths:
  - bukkit/src/main/java/io/github/mcvalac/mcbackpack/bukkit/
updated: 2026-12-22
---

# Platform Scheduling

- `MCBackpackLifecycle` creates one MCLibs `PlatformScheduler` with `PlatformSchedulers.create(plugin)` and passes it to the classes that need it. No code names a Folia type or calls the Bukkit scheduler.
- Every storage call answers off the game threads. Code that then touches a player or an inventory goes through `scheduler.runForEntity(player, task, retired)`; the `retired` task runs instead when the player has left.
- On Folia each player belongs to a region with its own thread, so two players' handlers can run at the same time. State shared between players lives in concurrent maps.
- The central server is probed with `runAsyncTimer`.
