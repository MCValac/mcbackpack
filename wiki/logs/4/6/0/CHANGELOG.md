# Changelog: 4.6.0

**Released:** 2026-12-26

Contents of a backpack that wait for the storage are kept in the local database of MCLibs, so MCBackpack writes no files for them any more.

## Added

- With the permission `mcbackpack.files`, which operators have, the AI can read and change text files in the folder of MCBackpack for you, in `/bp ask` and `/bp chat`.

## Changed

- Contents the storage did not take wait in `plugins/MCLibs/local.db`. They are stored as soon as the storage is back, also after a restart, as before.
- Contents that came too late, because another server opened the backpack since, stay in that database under a key that begins with `replaced-`. The console names the key.

## Removed

- The folder `plugins/MCBackpack/unsaved`.

## Upgrading

Look into `plugins/MCBackpack/unsaved` before you update. If it holds `.txt` files, start the server once more with your old version while the database is reachable: it stores them and deletes the files. **Version 4.6.0 does not read this folder.**

Update MCLibs to 0.12.0 first. Stop the server, replace the jars and start it. Never copy `plugins/MCLibs/local.db` to another server.
