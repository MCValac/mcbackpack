# Changelog — 2.1.0

**Released:** 2026-11-14

A minor release. Every backpack owner is registered in `accounts`, the table MCBackpack
shares with MCMultiverse, MCRealm and the other plugins keyed by `account_type` +
`account_uuid`, and MCBackpack soft depends on MCMultiverse and MCRealm.

## Added

- The shared `accounts` table on SQLite, MySQL and PostgreSQL, created with the same
  statement as every plugin that shares it; a unit test pins its SHA-256 (#24).
- An `accounts` collection on MongoDB with the same fields (#24).
- `MCMultiverse` and `MCRealm` in `softdepend` on every platform (#25).

## Changed

- `mcbackpacks` declares the owner columns in the shared types, with a composite foreign
  key to `accounts`; an owner is registered before a backpack is created for it or
  claimed by it (#24).
- SQLite connections enforce foreign keys, and the PostgreSQL URL sets
  `stringtype=unspecified` (#24).

## Removed

- The in-place owner column migration from 1.3.0 (#24).

## Upgrading

Nothing is in production, so no migration is shipped: start on an empty database. The
central backend is unchanged.
