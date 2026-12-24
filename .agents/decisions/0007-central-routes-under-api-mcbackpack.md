---
name: 0007 Central Routes Under /api/mcbackpack
description: The central backend calls /api/mcbackpack on MCEngine/server-axum 1.0.0 or newer, and encodes the backpack identifier.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[module-layout]]"
  - "[[plugin-descriptors]]"
---

# 0007 Central Routes Under /api/mcbackpack

## Context

`MCBackpackCentral` called `/v1/...`, which no released central server served for MCBackpack. The central server keeps one prefix per plugin.

## Decision

- Every path keeps its shape and starts with `/api/mcbackpack`. There is no fallback to `/v1`.
- The token is the server's `MCCENTRAL_SERVER_API_KEY`.
- The backpack identifier comes from an item, so it is URL-encoded and can never name another route.
- Failures follow `IMCBackpackDB`: a change fails its future, a read answers null, false or an empty list.

## Consequences

- `database.type: central` needs a central server of version 1.0.0 or newer. An older one answers `/health`, so the monitor calls it reachable while every backpack request answers 404.
