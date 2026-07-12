package io.github.mcvalac.mcbackpack.bukkit.integration;

import org.bukkit.Bukkit;

/**
 * Lightweight presence check for the optional <a href="https://github.com/MCOriax/mcidentity">MCIdentity</a>
 * dependency.
 * <p>
 * MCIdentity is a <strong>soft dependency</strong>: MCBackpack runs fine without it, but
 * integrates with it when present. This class deliberately references <em>no</em> MCIdentity
 * classes, so it is always safe to load and call even on servers where MCIdentity is absent.
 * Any code that actually touches the MCIdentity API lives in {@link MCIdentitySupport} and must
 * only be reached after {@link #isPresent()} returns {@code true}.
 * </p>
 */
public final class MCIdentityHook {

    /** The MCIdentity plugin name as declared in its {@code plugin.yml}. */
    public static final String PLUGIN_NAME = "MCIdentity";

    private MCIdentityHook() {
    }

    /**
     * @return {@code true} if the MCIdentity plugin is installed on this server.
     */
    public static boolean isPresent() {
        return Bukkit.getPluginManager().getPlugin(PLUGIN_NAME) != null;
    }
}
