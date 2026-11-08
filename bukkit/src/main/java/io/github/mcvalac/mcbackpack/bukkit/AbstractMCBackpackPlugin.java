package io.github.mcvalac.mcbackpack.bukkit;

import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.bukkit.agents.BukkitBackpackToolPort;
import io.github.mcvalac.mcbackpack.bukkit.agents.MCAgentsBridge;
import io.github.mcvalac.mcbackpack.bukkit.command.MCBackpackCommandManager;
import io.github.mcvalac.mcbackpack.bukkit.integration.AccountBinding;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleChatInput;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleInventoryClose;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleInventoryOpen;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleInventoryRestrict;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.LHandleChangeModelData;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.LHandleChangeTexture;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.LHandleCreateBackpack;
import io.github.mcvalac.mcbackpack.bukkit.manager.BackpackCooldownManager;
import io.github.mcvalac.mcbackpack.bukkit.manager.CentralServerMonitor;
import io.github.mcvalac.mcbackpack.bukkit.manager.PasswordInputManager;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.Schedulers;
import io.github.mcvalac.mcbackpack.bukkit.tabcompleter.MCBackpackTabCompleter;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcvalac.mcbackpack.common.account.PlayerAccounts;
import io.github.mcvalac.mcbackpack.common.central.MCBackpackCentral;
import io.github.mcvalac.mcbackpack.common.db.mongodb.MCBackpackMongoDB;
import io.github.mcvalac.mcbackpack.common.db.mysql.MCBackpackMySQL;
import io.github.mcvalac.mcbackpack.common.db.postgresql.MCBackpackPostgreSQL;
import io.github.mcvalac.mcbackpack.common.db.sqlite.MCBackpackSQLite;
import io.github.mcvalac.mcbackpack.tools.BackpackTools;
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

    /** Resolves the account (identity or player) a player's backpacks belong to. */
    private PlayerAccounts accounts;

    /** Underlying database implementation backing the provider. */
    private IMCBackpackDB database;

    /** Polls a remote backend's health so opens can be gated while it is unreachable; null for local backends. */
    private CentralServerMonitor centralServerMonitor;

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
        saveDefaultConfig();
        reloadConfig();

        // The 'enable' flag is read before anything else. When false, MCBackpack stays
        // installed but fully inactive: no scheduler, database, listeners, or commands.
        if (!getConfig().getBoolean("enable", false)) {
            getLogger().info("MCBackpack is disabled in config.yml (enable: false). Skipping startup.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        Schedulers.set(createScheduler());

        this.database = createDatabaseFromConfig();
        if (this.database == null) {
            getLogger().severe("Failed to initialize database. Disabling MCBackpack...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.provider = new MCBackpackProvider(this.database);

        // A remote backend (the central REST server) can be cold-booting or briefly
        // unreachable. Poll its health every 10 seconds so backpack opens are blocked while
        // it is down and resume automatically once it recovers. Local backends skip this.
        if (this.database.isRemote()) {
            this.centralServerMonitor = new CentralServerMonitor(this.database, getLogger());
            this.centralServerMonitor.start();
        }

        this.accounts = AccountBinding.bind(this);

        PasswordInputManager passwordManager = new PasswordInputManager();
        BackpackCooldownManager cooldownManager = new BackpackCooldownManager(REOPEN_COOLDOWN);
        MCBackpackCommandManager commandManager = new MCBackpackCommandManager(this, provider);

        registerListeners(passwordManager, cooldownManager);
        registerCommand(commandManager);

        // MCAgents is a soft dependency: when it is running, register the read-only AI
        // tools that let a player's agent list and inspect that player's own backpacks.
        MCAgentsBridge.register(this, BackpackTools.all(new BukkitBackpackToolPort(this, provider, accounts)));

        getLogger().info("MCBackpack has been enabled!");
    }

    @Override
    public void onDisable() {
        if (this.centralServerMonitor != null) {
            this.centralServerMonitor.stop();
            this.centralServerMonitor = null;
        }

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

        registeredListeners.add(new HandleInventoryOpen(this, provider, accounts, passwordManager, cooldownManager, centralServerMonitor));
        registeredListeners.add(new HandleInventoryClose(provider, cooldownManager));
        registeredListeners.add(new HandleChatInput(this, provider, passwordManager));
        registeredListeners.add(new HandleInventoryRestrict(this));
        registeredListeners.add(new LHandleChangeTexture(this, provider));
        registeredListeners.add(new LHandleChangeModelData(this));
        registeredListeners.add(new LHandleCreateBackpack(this, provider, accounts));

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
     * Builds the backpack database implementation selected by {@code database.type} in
     * {@code config.yml} — SQLite (the default), MySQL, PostgreSQL, MongoDB, or the
     * {@code central} REST server backend.
     *
     * @return a configured {@link IMCBackpackDB} instance, or {@code null} on failure.
     */
    private IMCBackpackDB createDatabaseFromConfig() {
        String dbType = getConfig().getString("database.type", "sqlite");

        try {
            switch (dbType.toLowerCase()) {
                case "central", "api" -> {
                    getLogger().info("Using Central REST server...");
                    String url = getConfig().getString("central_server.url", "");
                    String token = getConfig().getString("central_server.token", "");
                    int timeoutSeconds = getConfig().getInt("central_server.timeout_seconds", 10);
                    return new MCBackpackCentral(url, token, timeoutSeconds);
                }
                case "mysql", "mariadb" -> {
                    getLogger().info("Using MySQL Database...");
                    String host = getConfig().getString("database.mysql.host", "localhost");
                    String port = String.valueOf(getConfig().get("database.mysql.port", 3306));
                    String databaseName = getConfig().getString("database.mysql.database", "mcbackpack");
                    String user = getConfig().getString("database.mysql.username", "root");
                    String password = getConfig().getString("database.mysql.password", "mcbackpack");
                    boolean ssl = getConfig().getBoolean("database.mysql.ssl", false);
                    return new MCBackpackMySQL(host, port, databaseName, user, password, ssl);
                }
                case "postgresql", "postgres" -> {
                    getLogger().info("Using PostgreSQL Database...");
                    String host = getConfig().getString("database.postgresql.host", "localhost");
                    String port = String.valueOf(getConfig().get("database.postgresql.port", 5432));
                    String databaseName = getConfig().getString("database.postgresql.database", "mcbackpack");
                    String user = getConfig().getString("database.postgresql.username", "postgres");
                    String password = getConfig().getString("database.postgresql.password", "mcbackpack");
                    boolean ssl = getConfig().getBoolean("database.postgresql.ssl", false);
                    return new MCBackpackPostgreSQL(host, port, databaseName, user, password, ssl);
                }
                case "mongodb", "mongo" -> {
                    getLogger().info("Using MongoDB Database...");
                    String uri = getConfig().getString("database.mongodb.uri", "mongodb://localhost:27017");
                    String databaseName = getConfig().getString("database.mongodb.database", "mcbackpack");
                    return new MCBackpackMongoDB(uri, databaseName);
                }
                default -> {
                    getLogger().info("Using SQLite Database...");
                    String fileName = getConfig().getString("database.sqlite.file", "mcbackpack.db");
                    return new MCBackpackSQLite(getDataFolder().getPath(), fileName);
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

    /**
     * Gets the resolver that turns a player into the account their backpacks belong to.
     *
     * @return the account resolver, or {@code null} if not initialized.
     */
    public PlayerAccounts getAccounts() {
        return this.accounts;
    }
}
