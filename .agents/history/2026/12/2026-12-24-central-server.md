---
name: 2026-12-24 Central Server
description: Task record for moving the MCBackpack central client to the routes of the MCEngine central server.
tags:
  - agents/history
date: 2026-12-24
---

# Central Server

**Status:** done on branch `feat/central-server`

## Changes

- `MCBackpackCentral` calls `/api/mcbackpack/...` instead of `/v1/...` and encodes the backpack identifier, see [[0007-central-routes-under-api-mcbackpack]].
- `MCBackpackCentralTest` also checks claiming, listing, refused reads and password checks, and a server that is gone.
- The docs name `MCEngine/server-axum` 1.0.0 and `MCCENTRAL_SERVER_API_KEY`.

## Verification

- `./gradlew test build` passed. Not run against a real central server: the routes were still being written.
