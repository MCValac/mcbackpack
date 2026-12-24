package io.github.mcvalac.mcbackpack.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * The class the server loads. It only hands the server's calls to {@link MCBackpackLifecycle};
 * the API of the plugin is {@code MCBackpackProvider}.
 */
public final class MCBackpackPlugin extends JavaPlugin {

    private MCBackpackLifecycle lifecycle;

    @Override
    public void onEnable() {
        lifecycle = new MCBackpackLifecycle(this);
        lifecycle.start();
    }

    @Override
    public void onDisable() {
        lifecycle.stop();
    }
}
