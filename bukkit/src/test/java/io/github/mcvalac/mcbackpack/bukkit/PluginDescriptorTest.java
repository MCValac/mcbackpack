package io.github.mcvalac.mcbackpack.bukkit;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks the {@code plugin.yml} of the universal jar against the code it ships with. */
class PluginDescriptorTest {

    private final YamlConfiguration descriptor = YamlConfiguration.loadConfiguration(new InputStreamReader(
            getClass().getResourceAsStream("/plugin.yml"), StandardCharsets.UTF_8));

    @Test
    void theMainClassIsAConcretePlugin() throws ClassNotFoundException {
        // Not initialized: MCLibs, which it uses, is not on this class path.
        Class<?> main = Class.forName(descriptor.getString("main"), false, getClass().getClassLoader());
        assertTrue(JavaPlugin.class.isAssignableFrom(main));
        assertFalse(Modifier.isAbstract(main.getModifiers()));
        assertTrue(descriptor.getBoolean("folia-supported"));
    }

    @Test
    void onlyMcLibsIsRequired() {
        assertEquals(List.of("MCLibs"), descriptor.getStringList("depend"));
        assertEquals(List.of("MCIdentityProfessions", "MCAgents", "MCMultiverse", "MCRealm"),
                descriptor.getStringList("softdepend"));
    }
}
