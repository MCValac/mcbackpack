package io.github.mcvalac.mcbackpack.spigotmc;

import io.github.mcengine.mcextension.api.HostContext;
import io.github.mcengine.mcextension.common.MCExtensionManager;
import io.github.mcengine.mcextension.spigotmc.commands.MCExtensionCommand;
import io.github.mcengine.mcextension.spigotmc.context.SpigotHostContext;
import io.github.mcengine.mcextension.spigotmc.tabcompleters.MCExtensionTabCompleter;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcvalac.mcbackpack.common.db.api.MCBackpackAPI;
import io.github.mcvalac.mcbackpack.common.db.mysql.MCBackpackMySQL;
import io.github.mcvalac.mcbackpack.common.db.sqlite.MCBackpackSQLite;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.Executor;
import java.util.logging.Logger;

/**
 * Main plugin class for MCBackpack on SpigotMC.
 */
public final class MCBackpackPlugin extends JavaPlugin {

    /**
     * Provider serving as the central API and entry point for backpack operations.
     */
    private MCBackpackProvider provider;

    /**
     * Underlying database implementation backing the provider.
     */
    private IMCBackpackDB database;

    /**
     * Manager handling the dynamic loading and unloading of extensions.
     */
    private MCExtensionManager extensionManager;

    /**
     * Host context for MCExtension platform abstraction.
     */
    private HostContext hostContext;

    /**
     * Executor used to run extension lifecycle work off the main server thread.
     */
    private Executor asyncExecutor;

    @Override
    public void onEnable() {
        Logger logger = getLogger();

        saveDefaultConfig();
        reloadConfig();

        this.database = createDatabaseFromConfig();
        if (this.database == null) {
            logger.severe("Failed to initialize database. Disabling MCBackpack...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.provider = new MCBackpackProvider(this.database);

        logger.info("Loading extensions...");

        // Initialize MCExtension API via SpigotHostContext
        this.hostContext = new SpigotHostContext(this);
        this.extensionManager = new MCExtensionManager(-1, "spigotmc");

        // Use an asynchronous executor to match MCExtension's Async-First Design
        this.asyncExecutor = command -> Bukkit.getScheduler().runTaskAsynchronously(this, command);
        this.extensionManager.loadAllExtensions(this.hostContext, this.asyncExecutor);

        // Register MCExtension Commands & TabCompleter
        PluginCommand extensionCmd = getCommand("mcbackpack");
        if (extensionCmd != null) {
            extensionCmd.setExecutor(new MCExtensionCommand(this.hostContext, this.extensionManager, this.asyncExecutor));
            extensionCmd.setTabCompleter(new MCExtensionTabCompleter(this.extensionManager));
        } else {
            logger.warning("Command 'mcbackpack' is not defined in plugin.yml. Skipped command registration.");
        }

        logger.info("MCBackpack Plugin has been successfully enabled!");
    }

    @Override
    public void onDisable() {
        if (this.extensionManager != null && this.hostContext != null) {
            Executor disableExecutor = command -> {
                // If the plugin is still enabled, run the disable task asynchronously to prevent main thread blocking
                if (this.isEnabled()) {
                    Bukkit.getScheduler().runTaskAsynchronously(this, command);
                } else {
                    // Fallback to synchronous execution if the server is shutting down
                    command.run();
                }
            };
            this.extensionManager.disableAllExtensions(this.hostContext, disableExecutor);
        }
        if (this.provider != null) {
            this.provider.close();
        }
        getLogger().info("MCBackpack Plugin has been disabled!");
    }

    /**
     * Builds the backpack database implementation based on {@code config.yml}.
     *
     * @return A configured {@link IMCBackpackDB} instance.
     */
    private IMCBackpackDB createDatabaseFromConfig() {
        String dbType = getConfig().getString("db.type", "sqlite");

        if ("api".equalsIgnoreCase(dbType)) {
            getLogger().info("Using Remote API Database...");
            return new MCBackpackAPI();
        }

        if ("mysql".equalsIgnoreCase(dbType)) {
            getLogger().info("Using MySQL Database...");
            String host = getConfig().getString("db.mysql.host", "localhost");
            String port = getConfig().getString("db.mysql.port", "3306");
            String databaseName = getConfig().getString("db.mysql.database", "mcbackpack");
            String user = getConfig().getString("db.mysql.user", "root");
            String password = getConfig().getString("db.mysql.password", "mcbackpack");
            boolean ssl = Boolean.parseBoolean(getConfig().getString("db.mysql.ssl", "false"));
            return new MCBackpackMySQL(host, port, databaseName, user, password, ssl);
        }

        getLogger().info("Using SQLite Database...");
        String sqlitePath = getConfig().getString("db.sqlite.path", getDataFolder().getPath());
        return new MCBackpackSQLite(sqlitePath);
    }

    /**
     * Gets the {@link MCBackpackProvider} instance which serves as the central API.
     *
     * @return The active provider, or {@code null} if not initialized.
     */
    public MCBackpackProvider getProvider() {
        return this.provider;
    }
}
