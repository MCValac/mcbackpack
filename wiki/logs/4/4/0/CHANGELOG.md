# Changelog: 4.4.0

**Released:** 2026-12-25

Fixes from a security check of the plugin. Items can no longer be doubled or lost between servers, and passwords stay out of the log.

## Fixed

- A backpack with too much data was not saved and gave its old contents again. What does not fit now goes back to the player.
- Two servers could open one backpack and overwrite each other. An open backpack is now locked in the database. After a crash it is free again within 2 minutes.
- When a save fails, the contents are kept in the folder `unsaved` and saved again later.
- A password question works only for the backpack in your hand, for 60 seconds. It could open another one before.
- Wrong passwords: after 5 tries a player waits, from 30 seconds up to 1 hour.
- A backpack inside a bundle or shulker box is refused.
- The AI shows only backpacks the player carries.

## Changed

- `/bp setpwd`, `/bp changepwd` and `/bp deletepwd` take no password any more. The plugin asks for it in chat, where only you see it, because a server writes every command to its log.
- MySQL and PostgreSQL connections are encrypted when the database can do it. The new key `ssl: true` also checks the certificate.
- The central server must have an `https` address, unless it runs on the same machine. An issued key (`mcc_...`) signs each request and is never sent.
- For other plugins: `save` is now `edit(uuid, change)`.

## Upgrading

Needs MCLibs 0.8.0 or newer. Update MCLibs first. Delete the old backpack database, because its format changed, then replace the jar and restart. With the central server, update it to 1.1.0 too.
