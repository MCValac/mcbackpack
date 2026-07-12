package io.github.mcvalac.mcbackpack.bukkit;

import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.bukkit.command.MCBackpackCommandManager;
import io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentityHook;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleChatInput;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleInventoryClose;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleInventoryOpen;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleInventoryRestrict;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.LHandleChangeModelData;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.LHandleChangeTexture;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.LHandleCreateBackpack;
import io.github.mcvalac.mcbackpack.bukkit.manager.BackpackCooldownManager;
import io.github.mcvalac.mcbackpack.bukkit.manager.PasswordInputManager;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.Schedulers;
import io.github.mcvalac.mcbackpack.bukkit.tabcompleter.MCBackpackTabCompleter;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcvalac.mcbackpack.common.db.api.MCBackpackAPI;
import io.github.mcvalac.mcbackpack.common.db.mongodb.MCBackpackMongoDB;
import io.github.mcvalac.mcbackpack.common.db.mysql.MCBackpackMySQL;
import io.github.mcvalac.mcbackpack.common.db.postgresql.MCBackpackPostgreSQL;
import io.github.mcvalac.mcbackpack.common.db.sqlite.MCBackpackSQLite;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared bootstrap for every platform plugin entry point.
 * <p>
 * The enable/disable lifecycle, config loading, database wiring, listener and command
 * registration are identical across SpigotMC, PaperMC, and Folia. Each platform module
 * supplies only its scheduler via {@link #createScheduler()} and extends this class with a
 * concrete entry point, mirroring the multi-platform pattern used by MCIdentity.
 * </p>
 */
public abstract class AbstractMCBackpackPlugin extends JavaPlugin {

    /** The reopen cooldown applied after a backpack is closed. */
    private static final Duration REOPEN_COOLDOWN = Duration.ofSeconds(2);

    /** Provider serving as the central API and entry point for backpack operations. */
    private MCBackpackProvider provider;

    /** Underlying database implementation backing the provider. */
    private IMCBackpackDB database;

    /** Listeners registered during enable, tracked so they can be torn down on disable. */
    private final List<Listener> registeredListeners = new ArrayList<>();

    /**
     * Supplies the platform-specific scheduler installed during {@link #onEnable()}.
     *
     * @return the scheduler implementation for this platform.
     */
    protected abstract PlatformScheduler createScheduler();

    @Override
    public void onEnable() {
        Schedulers.set(createScheduler());

        saveDefaultConfig();
        reloadConfig();

        this.database = createDatabaseFromConfig();
        if (this.database == null) {
            getLogger().severe("Failed to initialize database. Disabling MCBackpack...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.provider = new MCBackpackProvider(this.database);

        if (MCIdentityHook.isPresent()) {
            getLogger().info("MCIdentity detected. Identity-aware integration is available.");
        }

        PasswordInputManager passwordManager = new PasswordInputManager();
        BackpackCooldownManager cooldownManager = new BackpackCooldownManager(REOPEN_COOLDOWN);
        MCBackpackCommandManager commandManager = new MCBackpackCommandManager(this, provider);

        registerListeners(passwordManager, cooldownManager);
        registerCommand(commandManager);

        getLogger().info("MCBackpack has been enabled!");
    }

    @Override
    public void onDisable() {
        for (Listener listener : registeredListeners) {
            HandlerList.unregisterAll(listener);
        }
        registeredListeners.clear();

        if (this.provider != null) {
            this.provider.close();
        }

        getLogger().info("MCBackpack has been disabled!");
    }

    /**
     * Registers every backpack listener and remembers each one for teardown.
     *
     * @param passwordManager the shared password-input state.
     * @param cooldownManager the shared reopen-cooldown state.
     */
    private void registerListeners(PasswordInputManager passwordManager, BackpackCooldownManager cooldownManager) {
        registeredListeners.clear();

        registeredListeners.add(new HandleInventoryOpen(this, provider, passwordManager, cooldownManager));
        registeredListeners.add(new HandleInventoryClose(provider, cooldownManager));
        registeredListeners.add(new HandleChatInput(this, provider, passwordManager));
        registeredListeners.add(new HandleInventoryRestrict(this));
        registeredListeners.add(new LHandleChangeTexture(this, provider));
        registeredListeners.add(new LHandleChangeModelData(this));
        registeredListeners.add(new LHandleCreateBackpack(this, provider));

        for (Listener listener : registeredListeners) {
            getServer().getPluginManager().registerEvents(listener, this);
        }
    }

    /**
     * Wires the {@code /bp} command (declared in each platform's {@code plugin.yml}) to the
     * shared command manager and tab completer.
     *
     * @param commandManager the dispatcher for backpack subcommands.
     */
    private void registerCommand(MCBackpackCommandManager commandManager) {
        PluginCommand command = getCommand("bp");
        if (command == null) {
            getLogger().warning("Command 'bp' is not defined in plugin.yml. Skipped command registration.");
            return;
        }
        command.setExecutor((sender, cmd, label, args) -> commandManager.dispatch(sender, args));
        command.setTabCompleter(new MCBackpackTabCompleter(commandManager));
    }

    /**
     * Builds the backpack database implementation selected by {@code db.type} in
     * {@code config.yml} — SQLite (the default), MySQL, PostgreSQL, MongoDB, or the remote
     * HTTP API backend.
     *
     * @return a configured {@link IMCBackpackDB} instance, or {@code null} on failure.
     */
    private IMCBackpackDB createDatabaseFromConfig() {
        String dbType = getConfig().getString("db.type", "sqlite");

        try {
            switch (dbType.toLowerCase()) {
                case "api" -> {
                    getLogger().info("Using Remote API Database...");
                    return new MCBackpackAPI();
                }
                case "mysql", "mariadb" -> {
                    getLogger().info("Using MySQL Database...");
                    String host = getConfig().getString("db.mysql.host", "localhost");
                    String port = getConfig().getString("db.mysql.port", "3306");
                    String databaseName = getConfig().getString("db.mysql.database", "mcbackpack");
                    String user = getConfig().getString("db.mysql.user", "root");
                    String password = getConfig().getString("db.mysql.password", "mcbackpack");
                    boolean ssl = Boolean.parseBoolean(getConfig().getString("db.mysql.ssl", "false"));
                    return new MCBackpackMySQL(host, port, databaseName, user, password, ssl);
                }
                case "postgresql", "postgres" -> {
                    getLogger().info("Using PostgreSQL Database...");
                    String host = getConfig().getString("db.postgresql.host", "localhost");
                    String port = getConfig().getString("db.postgresql.port", "5432");
                    String databaseName = getConfig().getString("db.postgresql.database", "mcbackpack");
                    String user = getConfig().getString("db.postgresql.user", "postgres");
                    String password = getConfig().getString("db.postgresql.password", "mcbackpack");
                    boolean ssl = Boolean.parseBoolean(getConfig().getString("db.postgresql.ssl", "false"));
                    return new MCBackpackPostgreSQL(host, port, databaseName, user, password, ssl);
                }
                case "mongodb", "mongo" -> {
                    getLogger().info("Using MongoDB Database...");
                    String uri = getConfig().getString("db.mongodb.uri", "mongodb://localhost:27017");
                    String databaseName = getConfig().getString("db.mongodb.database", "mcbackpack");
                    return new MCBackpackMongoDB(uri, databaseName);
                }
                default -> {
                    getLogger().info("Using SQLite Database...");
                    String sqlitePath = getConfig().getString("db.sqlite.path", getDataFolder().getPath());
                    return new MCBackpackSQLite(sqlitePath);
                }
            }
        } catch (RuntimeException e) {
            getLogger().severe("Failed to initialize the " + dbType + " database: " + e.getMessage());
            return null;
        }
    }

    /**
     * Gets the {@link MCBackpackProvider} instance which serves as the central API.
     *
     * @return the active provider, or {@code null} if not initialized.
     */
    public MCBackpackProvider getProvider() {
        return this.provider;
    }
}
