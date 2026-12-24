# Changelog: 4.2.0

**Released:** 2026-12-24

MCBackpack can tell you when a newer version exists.

## Added

- `/bp version check` tells you whether a newer version of MCBackpack exists. It needs
  `mcbackpack.version`, which operators have by default.
- MCBackpack makes the same check once after every server start and writes the result to the
  server log.

## Changed

- Needs MCLibs 0.5.0 or newer.

## Upgrading

Update MCLibs to 0.5.0 or newer together with MCBackpack, then restart. Data and existing commands
and permissions did not change. `config.yml` did not change.
