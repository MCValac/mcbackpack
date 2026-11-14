package io.github.mcvalac.mcbackpack.bukkit.integration;

import org.bukkit.plugin.Plugin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reflective binding to the live MCIdentity plugin.
 * <p>
 * MCBackpack reads whether MCIdentity is ready and the profession a player wears, from its
 * in-memory session cache, and nothing else. It never touches MCIdentity's database,
 * config, or item formats.
 * </p>
 * <p>
 * The lookup is resolved through the MCIdentity plugin's own classloader rather than against a
 * compile-time artifact. That keeps MCIdentity out of the build entirely: there is no
 * {@code compileOnly} coordinate to pin, no authenticated package registry to resolve it from,
 * and no recompile needed when MCIdentity publishes a new release. Bukkit's {@code softdepend}
 * declaration guarantees MCIdentity is loaded first when it is installed at all.
 * </p>
 * <p>
 * Every failure path returns empty, so a missing or incompatible MCIdentity degrades to "no
 * profession information" instead of breaking backpack behaviour.
 * </p>
 */
final class MCIdentityBridge {

    /** The MCIdentity class holding the provider singleton. */
    private static final String PROVIDER_CLASS = "io.github.mcoriax.mcidentity.common.MCIdentityProvider";

    private final Logger logger;
    private final Field providerInstance;
    private final Method hasDatabase;
    private final Method getActiveProfession;

    /**
     * Whether a lookup failure has already been logged, so a persistent problem does not flood
     * the console on every interaction.
     */
    private volatile boolean lookupFailureLogged;

    private MCIdentityBridge(Logger logger, Field providerInstance, Method hasDatabase,
                             Method getActiveProfession) {
        this.logger = logger;
        this.providerInstance = providerInstance;
        this.hasDatabase = hasDatabase;
        this.getActiveProfession = getActiveProfession;
    }

    /**
     * Resolves the lookup against the loaded MCIdentity plugin.
     * <p>
     * Called once on first use; the resolved handles are cached for the lifetime of the plugin.
     * </p>
     *
     * @param corePlugin the loaded MCIdentity plugin, used for its classloader.
     * @param logger     the logger used to report a binding or lookup failure.
     * @return the bound bridge, or empty when MCIdentity does not expose the expected provider.
     */
    static Optional<MCIdentityBridge> resolve(Plugin corePlugin, Logger logger) {
        try {
            ClassLoader loader = corePlugin.getClass().getClassLoader();
            Class<?> provider = Class.forName(PROVIDER_CLASS, false, loader);

            return Optional.of(new MCIdentityBridge(
                    logger,
                    provider.getField("instance"),
                    provider.getMethod("hasDatabase"),
                    provider.getMethod("getActiveProfession", UUID.class)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.severe("MCBackpack could not bind to the MCIdentity provider ("
                    + e.getClass().getSimpleName() + ": " + e.getMessage()
                    + "). The installed MCIdentity version may be incompatible; profession-aware"
                    + " integration stays disabled.");
            return Optional.empty();
        }
    }

    /**
     * @return {@code true} when MCIdentity's database is initialized and ready to answer queries.
     */
    boolean isReady() {
        try {
            return Boolean.TRUE.equals(hasDatabase.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            logLookupFailureOnce(e);
            return false;
        }
    }

    /**
     * Reads the system code of the profession the player is currently playing as.
     *
     * @param playerUuid the player to look up.
     * @return the active profession system code, or empty when unavailable.
     */
    Optional<String> activeProfession(UUID playerUuid) {
        try {
            Object provider = providerInstance.get(null);
            if (provider == null) {
                return Optional.empty();
            }

            Object result = getActiveProfession.invoke(provider, playerUuid);
            if (result instanceof Optional<?> value
                    && value.isPresent()
                    && value.get() instanceof String profession) {
                return Optional.of(profession);
            }
            return Optional.empty();
        } catch (ReflectiveOperationException | RuntimeException e) {
            logLookupFailureOnce(e);
            return Optional.empty();
        }
    }

    /**
     * Logs the first lookup failure at warning level and stays quiet afterwards.
     *
     * @param error the failure to report.
     */
    private void logLookupFailureOnce(Throwable error) {
        if (lookupFailureLogged) {
            return;
        }
        lookupFailureLogged = true;
        logger.log(Level.WARNING, "MCBackpack failed to read profession state from MCIdentity."
                + " Profession-aware integration returns no data until this is resolved."
                + " This message is logged once.", error);
    }
}
