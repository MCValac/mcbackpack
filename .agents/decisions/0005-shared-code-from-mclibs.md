---
name: 0005 Shared Code from MCLibs
description: MCBackpack uses the MCLibs server plugin for the agent contract, scheduling, head textures, the accounts table and the central client, and keeps no copies.
tags:
  - agents/decision
date: 2026-12-22
status: accepted
related:
  - "[[module-layout]]"
  - "[[host-bridges]]"
  - "[[0003-bind-optional-plugins-by-reflection]]"
---

# 0005 Shared Code from MCLibs

## Context

MCBackpack carried its own copies of code every MCEngine family plugin needs: a mirror of the MCAgents tool interface with a reflective adapter, a scheduler per server, head textures, the account key, the shared `accounts` table and a central server client.

## Decision

Depend on the MCLibs plugin at runtime (`depend` in `plugin.yml`) and compile against its published `plugin-libs-*` libraries as `compileOnly`. MCAgents stays a `softdepend`: it registers the MCLibs `AgentService` with Bukkit's services manager, and MCBackpack looks it up there. MCIdentity is still bound by reflection. This supersedes [[0003-bind-optional-plugins-by-reflection]].

## Consequences

- A change to the agent contract fails the build instead of failing at runtime.
- MCBackpack needs MCLibs 0.1.0 or newer on the server. The AI tools need an MCAgents that registers the `AgentService`.
- `Account` in the published API is the MCLibs type, whose identifier is a `UUID`.
- One class, `MCBackpackPlugin`, is the entry point on every server.
- The libraries resolve from GitHub Packages, so a build needs `GITHUB_ACTOR` and `GITHUB_TOKEN`.

## Evidence

- `build.gradle`, `platforms/engine/src/main/resources/plugin.yml`, [[2026-12-22-optimize-plugin]]
