# Changelog — 4.1.0

**Released:** 2026-12-24

The central server backend works. Earlier versions called addresses that no central server had.
Stored data, commands, permissions and config did not change.

## Changed

- Built and tested against the Minecraft 26.4 API. The same jar still runs on 26.3. Folia has no
  26.4 version yet.
- Every library is at its newest release, which removes versions with known vulnerabilities. MCLibs
  now downloads the database drivers for every plugin.
- `database.type: central` calls `/api/mcbackpack` and needs `MCEngine/server-axum` 1.0.0 or
  newer.

## Fixed

- A forged backpack item can no longer point a request to the central server at another address.

## Upgrading

1. Replace the MCBackpack jar, update MCLibs to 0.4.0 or newer, and restart.
2. With `database.type: central`: update the central server to 1.0.0 or newer first, and set
   `central_server.token` to its `MCCENTRAL_SERVER_API_KEY`.
