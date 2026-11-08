package io.github.mcvalac.mcbackpack.bukkit.agents;

import io.github.mcvalac.mcbackpack.tools.BackpackTools;
import io.github.mcvalac.mcbackpack.tools.MCAgentsToolAdapter;
import io.github.mcvalac.mcbackpack.tools.PluginTool;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Registers MCBackpack's AI tools with the running MCAgents, by reflection.
 * <p>
 * MCBackpack is not compiled against MCAgents: its {@code AITool} interface and provider are
 * looked up in the MCAgents plugin's class loader, so MCAgents' packages never have to be
 * resolved from another organization's registry. {@code softdepend: [MCAgents]} makes
 * MCAgents enable first when it is installed. Two provider calls are used:
 * </p>
 *
 * <pre>
 * void MCAgentsProvider#registerCategory(String, String)   (optional, newer MCAgents)
 * void MCAgentsProvider#registerTool(AITool)
 * </pre>
 * <p>
 * MCAgents has no {@code unregisterTool}: after reloading MCBackpack alone, the old tools
 * answer with an error until MCAgents restarts.
 * </p>
 */
public final class MCAgentsBridge {

    /** The plugin name to look for on the running server. */
    public static final String PLUGIN_NAME = "MCAgents";

    private MCAgentsBridge() {
    }

    /**
     * Registers the tools when MCAgents is running.
     *
     * @param plugin The MCBackpack plugin, for its server and logger.
     * @param tools  The tools.
     * @return The names handed to MCAgents; empty when MCAgents is absent or the binding failed.
     */
    public static List<String> register(Plugin plugin, List<PluginTool> tools) {
        Logger logger = plugin.getLogger();
        Plugin found = plugin.getServer().getPluginManager().getPlugin(PLUGIN_NAME);
        if (found == null || !found.isEnabled()) {
            logger.info(PLUGIN_NAME + " is not running; MCBackpack's AI tools are not registered.");
            return List.of();
        }
        try {
            Object provider = found.getClass().getMethod("getProvider").invoke(found);
            if (provider == null) {
                logger.warning(PLUGIN_NAME + " exposes no provider; MCBackpack's AI tools are not registered.");
                return List.of();
            }
            Class<?> toolInterface = MCAgentsToolAdapter.loadToolInterface(found.getClass().getClassLoader());
            Method registerTool = provider.getClass().getMethod("registerTool", toolInterface);
            try {
                provider.getClass().getMethod("registerCategory", String.class, String.class)
                        .invoke(provider, BackpackTools.CATEGORY_ID, BackpackTools.CATEGORY_DESCRIPTION);
            } catch (NoSuchMethodException e) {
                // An older MCAgents files the tools under the categories it already knows.
            }
            List<String> names = new ArrayList<>(tools.size());
            for (PluginTool tool : tools) {
                registerTool.invoke(provider, MCAgentsToolAdapter.create(toolInterface, tool));
                names.add(tool.getName());
            }
            logger.info("Registered " + names.size() + " AI tool(s) with " + PLUGIN_NAME + ": "
                    + String.join(", ", names) + ".");
            return List.copyOf(names);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            logger.warning("Could not register MCBackpack's AI tools with " + PLUGIN_NAME + ": " + cause + ".");
            return List.of();
        }
    }
}
