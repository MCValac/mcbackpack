# Changelog — 1.3.0

**Released:** 2026-11-08

A minor release. MCBackpack now builds and ships like the rest of the plugin family, records
which account owns each backpack, and offers read-only AI tools to MCAgents. MCIdentity and
MCAgents both stay optional.

## Added

- Every backpack records its owner as `account_type` + `account_uuid`, the key MCEconomy
  uses: `identity` + the creator's active identity when MCIdentity is installed, otherwise
  `player` + the player UUID. The owner is recorded, not enforced: a backpack still opens for
  whoever holds it.
- `Account`, and `create(uuid, texture, size, owner)`, `claim(uuid, owner)` and
  `listByAccount(owner, limit)` on `IMCBackpackProvider` and `IMCBackpackDB`, as default
  methods; `BackpackData#getOwner()`.
- A `tools` module, published as `mcbackpack-tools`, with the MCAgents tools
  `mcbackpack_list_my_backpacks` and `mcbackpack_get_held_backpack`. They answer only an
  online player, only with that player's own backpacks, and hide a locked backpack's
  contents. See [MCAgents AI Tools](../../../../tools.md).
- `.github/workflows/publish.yml` and `release.yml`, thin callers of `MCEngine/actions`.

## Changed

- `softdepend` is `[MCIdentity, MCAgents]`.
- The build applies the shared `io.github.mcengine.build-logic` 0.1.0 convention plugin,
  which needs a GitHub token with `read:packages` to resolve; Shadow is applied without a
  version.
- Compiles against Minecraft 26.3: `spigot-api`, `paper-api` and `folia-api` 26.3.
- Published POM names are `mcbackpack-{module}`, matching the artifactIds.

## Upgrading

Drop in the new jar. On first start, SQLite, MySQL and PostgreSQL tables gain the nullable
`account_type` and `account_uuid` columns and the `idx_mcbackpacks_account` index in place,
and MongoDB gains the matching index; no row is rewritten. A backpack created before 1.3.0 is
claimed by the first account that opens it. A central server needs the
`PUT /v1/backpacks/{uuid}/owner` and `GET /v1/accounts/{type}/{uuid}/backpacks` routes for
owners to be claimed and listed there; without them MCBackpack behaves as 1.2.0 did.
