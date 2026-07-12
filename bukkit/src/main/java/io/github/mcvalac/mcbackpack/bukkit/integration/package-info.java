/**
 * Optional integrations with other plugins that MCBackpack soft-depends on.
 * <p>
 * Currently this holds the {@link io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentityHook}
 * presence check and the {@link io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentitySupport}
 * bridge to the MCIdentity plugin. All access is guarded by a runtime presence check so MCBackpack
 * runs unchanged when the integration target is not installed.
 * </p>
 */
package io.github.mcvalac.mcbackpack.bukkit.integration;
