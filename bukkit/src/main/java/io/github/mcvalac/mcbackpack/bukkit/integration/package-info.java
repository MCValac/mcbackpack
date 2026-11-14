/**
 * Optional integrations with other plugins that MCBackpack soft-depends on.
 * <p>
 * Currently this holds the {@link io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentityHook}
 * presence check, the {@link io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentitySupport}
 * entry point (the worn profession), the reflective binding behind it, and the
 * {@link io.github.mcvalac.mcbackpack.bukkit.integration.AccountBinding} that keys backpacks to
 * the player account. No integration target appears in the build:
 * each is resolved at runtime through its own plugin classloader, and every call returns empty
 * when the target is absent, so MCBackpack runs unchanged without it.
 * </p>
 */
package io.github.mcvalac.mcbackpack.bukkit.integration;
