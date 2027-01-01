---
name: Worn Profession from MCIdentityProfessions
description: The profession system left the MCIdentity core, so the reflective bridge reads MCIdentityProfessions.
tags:
  - agents/history
date: 2027-01-01
---

# Worn Profession from MCIdentityProfessions

MCIdentity 9.0.0 holds only the identity system. Professions are in MCIdentityProfessions.

- `MCIdentityBridge` reads `MCIdentityProfessionsProvider#getActiveProfession`; `softdepend` names MCIdentityProfessions instead of MCIdentity.
- The public classes `MCIdentityHook` and `MCIdentitySupport` keep their names, so callers still compile.
- Version 4.9.0.

## Verification

- Not built with Gradle on Java 25 and not run on a live server.
