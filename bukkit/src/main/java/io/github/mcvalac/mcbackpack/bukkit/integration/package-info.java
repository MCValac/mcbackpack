/**
 * The optional MCIdentity integration: the
 * {@link io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentityHook} presence check, the
 * {@link io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentitySupport} entry point (the
 * worn profession) and the reflective binding behind it. MCIdentity is resolved at runtime
 * through its own class loader and never appears in the build; every call returns empty when
 * it is absent.
 */
package io.github.mcvalac.mcbackpack.bukkit.integration;
