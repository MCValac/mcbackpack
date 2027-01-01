package io.github.mcvalac.mcbackpack.bukkit.integration;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicesManager;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reflective binding to the live MCIdentityProfessions plugin.
 * <p>
 * MCBackpack loads {@code MCIdentityProfessionsProvider} from the services manager and reads the
 * profession a player wears, and nothing else. It never touches MCIdentityProfessions's database,
 * config, or item formats.
 * </p>
 * <p>
 * The lookup is resolved through the MCIdentityProfessions plugin's own classloader rather than against a
 * compile-time artifact. That keeps MCIdentityProfessions out of the build entirely: there is no
 * {@code compileOnly} coordinate to pin, no authenticated package registry to resolve it from,
 * and no recompile needed when MCIdentityProfessions publishes a new release. Bukkit's {@code softdepend}
 * declaration guarantees MCIdentityProfessions is loaded first when it is installed at all.
 * </p>
 * <p>
 * Every failure path returns empty, so a missing or incompatible MCIdentityProfessions degrades to "no
 * profession information" instead of breaking backpack behaviour.
 * </p>
 */
final class MCIdentityBridge {

    /** The class MCIdentityProfessions 0.1.0 and newer registers as its service. */
    private static final String PROVIDER_CLASS = "io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider";

    private final Plugin corePlugin;
    private final ServicesManager services;
    private final Logger logger;
    private final Class<?> providerClass;
    private final Method getActiveProfession;

    /**
     * Whether a lookup failure has already been logged, so a persistent problem does not flood
     * the console on every interaction.
     */
    private volatile boolean lookupFailureLogged;

    private MCIdentityBridge(Plugin corePlugin, ServicesManager services, Logger logger, Class<?> providerClass,
                             Method getActiveProfession) {
        this.corePlugin = corePlugin;
        this.services = services;
        this.logger = logger;
        this.providerClass = providerClass;
        this.getActiveProfession = getActiveProfession;
    }

    /**
     * Resolves the lookup against the loaded MCIdentityProfessions plugin.
     * <p>
     * Called once on first use; the resolved handles are cached for the lifetime of the plugin.
     * </p>
     *
     * @param corePlugin the loaded MCIdentityProfessions plugin, used for its classloader.
     * @param services   where MCIdentityProfessions registers its provider.
     * @param logger     the logger used to report a binding or lookup failure.
     * @return the bound bridge, or empty when MCIdentityProfessions does not expose the expected provider.
     */
    static Optional<MCIdentityBridge> resolve(Plugin corePlugin, ServicesManager services, Logger logger) {
        try {
            ClassLoader loader = corePlugin.getClass().getClassLoader();
            Class<?> provider = Class.forName(PROVIDER_CLASS, false, loader);

            return Optional.of(new MCIdentityBridge(corePlugin, services, logger, provider,
                    provider.getMethod("getActiveProfession", UUID.class)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.severe("MCBackpack could not bind to the MCIdentityProfessions provider ("
                    + e.getClass().getSimpleName() + ": " + e.getMessage()
                    + "). MCIdentityProfessions 0.1.0 or newer is required; profession-aware"
                    + " integration stays disabled.");
            return Optional.empty();
        }
    }

    /**
     * @return {@code true} when MCIdentityProfessions has registered its provider.
     */
    boolean isReady() {
        return provider() != null;
    }

    /** MCIdentityProfessions's provider, or null while it is disabled. */
    private Object provider() {
        Object provider = services.load(providerClass);
        if (provider == null && corePlugin.isEnabled()) {
            logLookupFailureOnce(new IllegalStateException(
                    "MCIdentityProfessions offers no MCIdentityProfessionsProvider service; 0.1.0 or newer is required."));
        }
        return provider;
    }

    /**
     * Reads the system code of the profession the player is currently playing as.
     *
     * @param playerUuid the player to look up.
     * @return the active profession system code, or empty when unavailable.
     */
    Optional<String> activeProfession(UUID playerUuid) {
        try {
            Object provider = provider();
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
        logger.log(Level.WARNING, "MCBackpack failed to read profession state from MCIdentityProfessions."
                + " Profession-aware integration returns no data until this is resolved."
                + " This message is logged once.", error);
    }
}
