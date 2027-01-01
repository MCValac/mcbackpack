# Changelog: 4.9.0

**Released:** 2027-01-01

The worn profession is now read from MCIdentityProfessions, which left the MCIdentity core.

## Changed

- The optional profession integration needs MCIdentityProfessions 0.1.0 or newer. `softdepend` names it instead of MCIdentity.

## Upgrading

Stop the server, replace the jar and start the server. A server that uses professions also needs MCIdentity 9.0.0 or newer and MCIdentityProfessions.
