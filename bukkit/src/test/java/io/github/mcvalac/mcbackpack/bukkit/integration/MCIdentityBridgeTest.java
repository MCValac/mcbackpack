package io.github.mcvalac.mcbackpack.bukkit.integration;

import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicesManager;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MCIdentityBridgeTest {

    private final ServicesManager services = mock(ServicesManager.class);
    private final MCIdentityBridge bridge = MCIdentityBridge
            .resolve(mock(Plugin.class), services, Logger.getLogger("MCIdentityBridgeTest")).orElseThrow();

    @Test
    void readsTheProfessionThroughTheRegisteredProvider() {
        UUID player = UUID.randomUUID();
        assertEquals(Optional.empty(), bridge.activeProfession(player));

        when(services.load(MCIdentityProfessionsProvider.class)).thenReturn(new MCIdentityProfessionsProvider());
        assertEquals(Optional.of("miner"), bridge.activeProfession(player));
    }
}
