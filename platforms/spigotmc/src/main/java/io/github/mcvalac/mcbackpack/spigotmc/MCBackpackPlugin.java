package io.github.mcvalac.mcbackpack.spigotmc;

import io.github.mcvalac.mcbackpack.bukkit.AbstractMCBackpackPlugin;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.BukkitPlatformScheduler;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.PlatformScheduler;

/**
 * SpigotMC entry point. Installs the classic Bukkit scheduler and inherits the shared
 * bootstrap from {@link AbstractMCBackpackPlugin}.
 */
public final class MCBackpackPlugin extends AbstractMCBackpackPlugin {

    @Override
    protected PlatformScheduler createScheduler() {
        return new BukkitPlatformScheduler(this);
    }
}
