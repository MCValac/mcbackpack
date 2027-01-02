package io.github.mcvalac.mcbackpack.bukkit;

import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.PlayerLookupTool;
import io.github.mcengine.mclibs.bukkit.item.PluginItemLookup;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformTask;
import io.github.mcengine.mclibs.bukkit.settings.LocalData;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.common.BackpackLogEntries;
import io.github.mcvalac.mcbackpack.common.db.TrackedBackpackDB;
import io.github.mcvalac.mcbackpack.bukkit.agents.BukkitBackpackToolPort;
import io.github.mcvalac.mcbackpack.bukkit.command.MCBackpackCommandManager;
import io.github.mcvalac.mcbackpack.bukkit.command.util.CHandleGiveBackpack;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackItems;
import io.github.mcvalac.mcbackpack.bukkit.item.BackpackKeys;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleChatInput;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleInventoryClose;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleInventoryOpen;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.HandleInventoryRestrict;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.LHandleChangeModelData;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.LHandleChangeTexture;
import io.github.mcvalac.mcbackpack.bukkit.listener.util.LHandleCreateBackpack;
import io.github.mcvalac.mcbackpack.bukkit.manager.BackpackCooldownManager;
import io.github.mcvalac.mcbackpack.bukkit.manager.CentralServerMonitor;
import io.github.mcvalac.mcbackpack.bukkit.password.PasswordDialog;
import io.github.mcvalac.mcbackpack.bukkit.password.PasswordGuesses;
import io.github.mcvalac.mcbackpack.bukkit.password.PasswordPrompts;
import io.github.mcvalac.mcbackpack.bukkit.session.BackpackOpener;
import io.github.mcvalac.mcbackpack.bukkit.session.BackpackSessions;
import io.github.mcvalac.mcbackpack.bukkit.session.UnsavedBackpacks;
import io.github.mcvalac.mcbackpack.bukkit.tabcompleter.MCBackpackTabCompleter;
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcvalac.mcbackpack.tools.BackpackTools;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.Listener;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.util.List;
import java.util.logging.Level;

/**
 * MCBackpack's start and stop on SpigotMC, PaperMC and Folia.
 */
final class MCBackpackLifecycle {

    /** How long a player waits after closing a backpack. */
    private static final Duration REOPEN_COOLDOWN = Duration.ofSeconds(2);

    /** How long a stopping server waits for the contents of open backpacks to be stored. */
    private static final Duration SAVE_TIMEOUT = Duration.ofSeconds(20);

    /** Four tries before a lock becomes stale. */
    private static final Duration REFRESH_PERIOD = Duration.ofSeconds(30);

    private final JavaPlugin plugin;

    /** The database with its running changes, which closes last. */
    private TrackedBackpackDB database;

    private BackpackSessions sessions;
    private PlatformScheduler scheduler;

    /** Keeps the locks of open backpacks and tries again to store contents; null before a complete start. */
    private PlatformTask refresh;

    /** Watches the central server; null for a local database. */
    private CentralServerMonitor centralMonitor;

    /**
     * @param plugin The plugin this starts and stops.
     */
    MCBackpackLifecycle(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts the plugin. */
    void start() {
        PluginSettings.load(plugin, DefaultSettings.YAML);

        UnsavedBackpacks backup;
        try {
            backup = new UnsavedBackpacks(LocalData.of(plugin), plugin.getLogger());
            this.database = new TrackedBackpackDB(PluginLogs.of(plugin).observe(IMCBackpackDB.class,
                    BackpackDatabases.open(plugin.getConfig(), plugin.getDataFolder(), plugin.getLogger()),
                    BackpackLogEntries::describe));
        } catch (IllegalArgumentException e) {
            plugin.getLogger().severe("MCBackpack does not start, check the settings: " + e.getMessage());
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to initialize database. Disabling MCBackpack...", e);
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            return;
        }
        MCBackpackProvider provider = new MCBackpackProvider(database);

        this.scheduler = PlatformSchedulers.create(plugin);
        this.sessions = new BackpackSessions(database, scheduler, backup, plugin.getLogger());
        this.refresh = scheduler.runAsyncTimer(sessions::refresh, 0, REFRESH_PERIOD.toMillis());
        BackpackKeys keys = new BackpackKeys(plugin);
        if (database.isRemote()) {
            this.centralMonitor = new CentralServerMonitor(database, scheduler, plugin.getLogger());
        }

        PasswordPrompts prompts = new PasswordPrompts();
        PasswordDialog dialog = new PasswordDialog(provider, prompts, new PasswordGuesses(), keys, scheduler);
        registerListeners(provider, keys, prompts, dialog);
        CHandleGiveBackpack give = new CHandleGiveBackpack(plugin, keys, scheduler);
        registerCommand(new MCBackpackCommandManager(plugin, provider, dialog, keys, give));

        // MCAgents is optional. When it runs, a player's agent can read that player's backpacks.
        AgentServices.find(plugin).ifPresent(service ->
                service.registerCategory(BackpackTools.CATEGORY_ID, BackpackTools.CATEGORY_DESCRIPTION));
        BukkitBackpackToolPort port = new BukkitBackpackToolPort(plugin, provider, keys, scheduler, give);
        AgentServices.register(plugin, BackpackTools.all(port));
        AgentServices.register(plugin, List.of(PlayerLookupTool.of(plugin.getServer(), "mcbackpack_get_player_backpacks",
                "List the backpacks one player owns, oldest first, with the size and, without a password, what each holds.",
                BackpackTools.CATEGORY_ID, "mcbackpack.tool.mcbackpack_get_player_backpacks", port::describe)));

        PluginItemLookup.register(plugin, new BackpackItems(plugin, keys));
        plugin.getServer().getServicesManager().register(MCBackpackProvider.class, provider, plugin, ServicePriority.Normal);
        plugin.getLogger().info("MCBackpack has been enabled!");
    }

    /** Stops the plugin, also after a refused or failed start. */
    void stop() {
        if (this.centralMonitor != null) {
            this.centralMonitor.stop();
        }
        // Bukkit disables plugins before it closes the inventories of players.
        if (this.refresh != null) {
            this.refresh.cancel();
            this.sessions.shutdown(SAVE_TIMEOUT);
        }
        plugin.getServer().getServicesManager().unregisterAll(plugin);
        if (this.database != null) {
            this.database.close();
        }
        plugin.getLogger().info("MCBackpack has been disabled!");
    }

    private void registerListeners(MCBackpackProvider provider, BackpackKeys keys, PasswordPrompts prompts,
                                   PasswordDialog dialog) {
        BackpackCooldownManager cooldowns = new BackpackCooldownManager(REOPEN_COOLDOWN);
        BackpackOpener opener = new BackpackOpener(provider, sessions, dialog, keys, scheduler, plugin.getLogger());
        for (Listener listener : List.of(
                new HandleInventoryOpen(keys, opener, prompts, cooldowns, centralMonitor),
                new HandleInventoryClose(sessions, cooldowns),
                new HandleChatInput(prompts),
                new HandleInventoryRestrict(keys),
                new LHandleChangeTexture(provider, keys),
                new LHandleChangeModelData(keys),
                new LHandleCreateBackpack(provider, keys, scheduler))) {
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        }
    }

    private void registerCommand(MCBackpackCommandManager commands) {
        PluginCommand command = plugin.getCommand("bp");
        command.setExecutor((sender, cmd, label, args) -> commands.dispatch(sender, args));
        command.setTabCompleter(new MCBackpackTabCompleter(commands));
        PluginVersions.enable(plugin, "bp", "mcbackpack.version");
        AgentCommands.enable(plugin, "bp", "mcbackpack");
        PluginLogs.enable(plugin, "bp", "mcbackpack");
    }
}
