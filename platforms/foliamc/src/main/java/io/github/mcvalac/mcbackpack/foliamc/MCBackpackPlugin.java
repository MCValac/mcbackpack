package io.github.mcvalac.mcbackpack.foliamc;

import io.github.mcvalac.mcbackpack.bukkit.AbstractMCBackpackPlugin;
import io.github.mcvalac.mcbackpack.bukkit.scheduler.PlatformScheduler;
import io.github.mcvalac.mcbackpack.foliamc.scheduler.FoliaPlatformScheduler;

/**
 * FoliaMC entry point. Installs the region-aware scheduler and inherits the shared
 * bootstrap from {@link AbstractMCBackpackPlugin}.
 */
public final class MCBackpackPlugin extends AbstractMCBackpackPlugin {

    @Override
    protected PlatformScheduler createScheduler() {
        return new FoliaPlatformScheduler(this);
    }
}
