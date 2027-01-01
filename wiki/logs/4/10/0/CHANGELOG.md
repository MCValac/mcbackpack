# Changelog: 4.10.0

**Released:** 2027-01-01

MCBackpack ships no `settings.yml` any more, and needs MCLibs 0.15.0.

## Changed

- The default settings are part of the plugin's code. Your settings stay in the database of MCLibs and are read as before.
- The AI key and models are set once for every plugin, as settings of MCLibs: `/mclibs settings set MCLibs agents.text <model>`.

## Upgrading

Stop the server, update MCLibs to 0.15.0 or newer together with every other MCEngine plugin, replace the jar and start the server.
