---
name: 0003 Bind Optional Plugins by Reflection
description: MCIdentity and MCAgents are soft dependencies bound through their own class loaders and never declared in a build file.
tags:
  - agents/decision
date: 2026-11-08
status: superseded
related:
  - "[[host-bridges]]"
  - "[[module-layout]]"
---

# 0003 Bind Optional Plugins by Reflection

> [!warning] Superseded
> Replaced by [[0005-shared-code-from-mclibs]]. Only MCIdentity is still bound by reflection.

## Context

MCIdentity and MCAgents are separate plugins that may be absent, and no other registry should be needed to build.

## Decision

MCIdentity and MCAgents are listed under `softdepend`, resolved at runtime by `MCIdentityBridge` and `MCAgentsBridge`, and absent from every `build.gradle`.

## Consequences

- Every call degrades to empty or no-op when the plugin is absent.
- No extra authenticated repository is needed to build.

## Evidence

- `bukkit/build.gradle` (comment on the absent coordinates), `platforms/*/src/main/resources/plugin.yml`
- [[2026-11-08-mcbackpack-modernize]]
