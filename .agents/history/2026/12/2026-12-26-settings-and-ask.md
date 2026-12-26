---
name: Settings in the Database, Ask and Chat
description: MCLibs keeps the settings, and the command got ask and chat.
tags:
  - agents/history
date: 2026-12-26
---

# Settings in the Database, Ask and Chat

- `settings.yml` replaces `config.yml`, and `/bp ask` and `/bp chat` were added: [[0010-settings-from-mclibs]].

## Verification

- `./gradlew build` passes, and the jar links against folia-api 26.3.
