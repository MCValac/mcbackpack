package io.github.mcvalac.mcbackpack.bukkit;

import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcvalac.mcbackpack.common.db.TrackedBackpackDB;
import io.github.mcvalac.mcbackpack.bukkit.agents.BukkitBackpackToolPort;
import io.github.mcvalac.mcbackpack.bukkit.command.MCBackpackCommandManager;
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
import io.github.mcvalac.mcbackpack.bukkit.manager.PasswordInputManager;
import io.github.mcvalac.mcbackpack.bukkit.session.BackpackOpener;
import io.github.mcvalac.mcbackpack.bukkit.session.BackpackSessions;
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
 * MCBackpack's entry point on SpigotMC, PaperMC and Folia.
 */
public final class MCBackpackPlugin extends JavaPlugin {

    /** How long a player waits after closing a backpack. */
    private static final Duration REOPEN_COOLDOWN = Duration.ofSeconds(2);

    /** How long a stopping server waits for the contents of open backpacks to be stored. */
    private static final Duration SAVE_TIMEOUT = Duration.ofSeconds(20);

    /** The database with its running changes, which closes last. */
    private TrackedBackpackDB database;

    private BackpackSessions sessions;
    private PlatformScheduler scheduler;

    /** Watches the central server; null for a local database. */
    private CentralServerMonitor centralMonitor;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!getConfig().getBoolean("enable", false)) {
            getLogger().info("MCBackpack is disabled in config.yml (enable: false). Skipping startup.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        try {
            this.database = new TrackedBackpackDB(BackpackDatabases.open(getConfig(), getDataFolder(), getLogger()));
        } catch (RuntimeException e) {
            getLogger().log(Level.SEVERE, "Failed to initialize database. Disabling MCBackpack...", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        MCBackpackProvider provider = new MCBackpackProvider(database);

        this.sessions = new BackpackSessions(provider, getLogger());
        this.scheduler = PlatformSchedulers.create(this);
        BackpackKeys keys = new BackpackKeys(this);
        if (database.isRemote()) {
            this.centralMonitor = new CentralServerMonitor(database, scheduler, getLogger());
        }

        registerListeners(provider, keys);
        registerCommand(new MCBackpackCommandManager(this, provider, keys));

        // MCAgents is optional. When it runs, a player's agent can read that player's backpacks.
        AgentServices.find(this).ifPresent(service ->
                service.registerCategory(BackpackTools.CATEGORY_ID, BackpackTools.CATEGORY_DESCRIPTION));
        AgentServices.register(this, BackpackTools.all(new BukkitBackpackToolPort(this, provider, keys, scheduler)));

        getServer().getServicesManager().register(MCBackpackProvider.class, provider, this, ServicePriority.Normal);
        getLogger().info("MCBackpack has been enabled!");
    }

    @Override
    public void onDisable() {
        if (this.centralMonitor != null) {
            this.centralMonitor.stop();
        }
        // Bukkit disables plugins before it closes the inventories of players.
        if (this.scheduler != null) {
            this.sessions.shutdown(this.scheduler::owns, getDataFolder().toPath().resolve("unsaved"), SAVE_TIMEOUT);
        }
        getServer().getServicesManager().unregisterAll(this);
        if (this.database != null) {
            this.database.close();
        }
        getLogger().info("MCBackpack has been disabled!");
    }

    private void registerListeners(MCBackpackProvider provider, BackpackKeys keys) {
        PasswordInputManager passwords = new PasswordInputManager();
        BackpackCooldownManager cooldowns = new BackpackCooldownManager(REOPEN_COOLDOWN);
        BackpackOpener opener = new BackpackOpener(provider, sessions, passwords, scheduler, getLogger());
        for (Listener listener : List.of(
                new HandleInventoryOpen(keys, opener, passwords, cooldowns, centralMonitor),
                new HandleInventoryClose(sessions, cooldowns),
                new HandleChatInput(provider, passwords, opener, scheduler),
                new HandleInventoryRestrict(keys),
                new LHandleChangeTexture(provider, keys),
                new LHandleChangeModelData(keys),
                new LHandleCreateBackpack(provider, keys, scheduler))) {
            getServer().getPluginManager().registerEvents(listener, this);
        }
    }

    private void registerCommand(MCBackpackCommandManager commands) {
        PluginCommand command = getCommand("bp");
        command.setExecutor((sender, cmd, label, args) -> commands.dispatch(sender, args));
        command.setTabCompleter(new MCBackpackTabCompleter(commands));
    }
}
