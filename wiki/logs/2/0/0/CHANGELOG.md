# Changelog — 2.0.0

**Released:** 2026-11-14

A major release. MCIdentity 5.0.0 gives each player one character that wears one
profession at a time, so every backpack is now owned by the player account
(`player` plus the player UUID), whatever profession is worn.

## Changed

- Every new backpack records `account_type = player` and the player UUID as its owner (#21).
- `MCIdentityBridge` binds only `hasDatabase` and `getActiveProfession(UUID)` (#21).

## Removed

- `Account.IDENTITY` and `Account.identity(UUID)` from the `api` (#21).
- `IdentitySource` and `PlayerAccounts.identities` from `common` (#21).
- `MCIdentitySupport.activeIdentity` from `bukkit`; `activeProfession` stays (#21).

## Upgrading

Use MCIdentity 5.0.0 or later, or run without it. Plugins that built an identity account
through the API use `Account.player(UUID)` instead.
