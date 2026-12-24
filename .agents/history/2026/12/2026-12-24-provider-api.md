---
name: 2026-12-24 Provider API
description: Task record for making MCBackpackProvider the one API file, moving to MCIdentity 7.0.0 and making the skills stand alone; planned version 4.0.0.
tags:
  - agents/history
date: 2026-12-24
---

# Provider API

**Status:** local branches, not merged

## Goal

One API file that other plugins take from Bukkit's services manager, and skills that can be followed on their own.

## Tasks

| # | Title | Branch |
|---|---|---|
| 1 | One API file | `refactor/provider-api` |
| 2 | Skills | `docs/agent-skill` |

## Progress

### Task 1: refactor/provider-api

- Decision: [[0006-one-api-file]].
- `TrackedBackpackDB` took over the tracking of running changes. `BackpackSessions` did not change.
- `MCIdentityBridge` takes the provider of MCIdentity 7.0.0 from the services manager, see [[host-bridges]].

### Task 2: docs/agent-skill

- Seven published skills under `skills/`; the repository skills stand alone, with a new `add-provider-function`.
- The Java examples compile against the built jars and plugin-libs 0.2.0.
