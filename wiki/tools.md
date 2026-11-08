# MCAgents AI Tools

[← Back to README](../README.md)

When [MCAgents](https://github.com/MCPaimon/mcagents) is installed, MCBackpack registers two
AI tools with it, so a player's agent can answer questions such as "which backpacks do I
own?" or "what is in the backpack I'm holding?". MCAgents is a **soft dependency**: without
it MCBackpack runs unchanged and registers nothing.

**Contents**

1. [The tools](#1-the-tools)
2. [Who may call them](#2-who-may-call-them)
3. [How they are bound](#3-how-they-are-bound)
4. [Known limits](#4-known-limits)

---

## 1. The tools

Both tools are filed under the MCAgents category `mcbackpack` and are read-only.

| Tool | Arguments | Answers with |
|---|---|---|
| `mcbackpack_list_my_backpacks` | `limit` (1–20, default 10) | The backpacks the caller's account owns, oldest first: size, used slots and an item line per item type. |
| `mcbackpack_get_held_backpack` | none | The same description of the backpack in the caller's main hand. |

The caller's account is the one their backpacks are recorded under (see
[System Architecture §4.1](system.md#41-owner-accounts)): their active identity when
MCIdentity is installed, otherwise the player. A backpack locked with a password is listed
with its size only; its contents stay hidden.

---

## 2. Who may call them

Only an online, in-game player. The server, the console and any caller MCAgents cannot name
get `Error: This tool is only available to an in-game player.` No argument names another
player, so a tool can only ever read the caller's own backpacks, and no permission node is
needed.

---

## 3. How they are bound

MCBackpack never compiles against MCAgents. The `tools` module holds the tool definitions
and `MCAgentsToolAdapter`, which builds a `java.lang.reflect.Proxy` of
`io.github.mcpaimon.mcagents.tools.AITool` from the MCAgents plugin's class loader. On enable,
`bukkit.agents.MCAgentsBridge` calls MCAgents' `registerCategory` (when the installed version
has it) and `registerTool` for each tool. `softdepend: [MCIdentity, MCAgents]` in `plugin.yml`
makes MCAgents enable first. Item stacks are read and decoded on the player's own thread, so
the tools are safe on Folia.

The module is published as `io.github.mcvalac:mcbackpack-tools`.

---

## 4. Known limits

- MCAgents has no way to unregister a tool. After reloading MCBackpack alone, the old tools
  answer with an error until MCAgents restarts as well.
- On the central backend, listing needs the central server's
  `GET /v1/accounts/{type}/{uuid}/backpacks` route; a server without it lists nothing.
