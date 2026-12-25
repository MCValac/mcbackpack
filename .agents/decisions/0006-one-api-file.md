---
name: 0006 One API File
description: MCBackpackProvider in common is the only API, delegates only, and is offered through Bukkit's services manager.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[module-layout]]"
  - "[[backpack-sessions]]"
---

# 0006 One API File

## Context

The interface `IMCBackpackProvider` repeated the class that implemented it, which also tracked running changes and was reached through a static instance.

## Decision

`MCBackpackProvider` is the one API file: each function delegates and does nothing else. The interface, the static instance and `MCBackpackPlugin.getProvider()` are gone. Tracking and closing live in `common.db.TrackedBackpackDB`. The plugin registers the provider with Bukkit's services manager.

## Consequences

- Other plugins load the provider from the services manager.
- `BackpackSessions` works on `IMCBackpackDB` directly: the lock of an open backpack is no API for other plugins, which change contents with `edit`.
- `close`, `changePwd` and `create` without an owner are no longer part of the API.
- `ProviderIsAnApiFileTest` fails when logic moves into the provider.
