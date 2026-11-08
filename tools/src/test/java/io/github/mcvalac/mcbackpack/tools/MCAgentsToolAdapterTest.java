package io.github.mcvalac.mcbackpack.tools;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MCAgentsToolAdapterTest {

    /** Stands in for MCAgents' AITool interface. */
    public interface FakeAITool {
        String getName();

        String getDescription();

        String getParametersJsonSchema();

        List<String> getCategories();

        CompletableFuture<String> execute(Map<String, Object> arguments, Object account);
    }

    /** Stands in for MCAgents' AIAccount record. */
    public record FakeAccount(String accountType, String accountUuid) {
    }

    @Test
    void forwardsEveryCallAndReadsTheAccount() {
        FakePort port = new FakePort();
        java.util.UUID player = java.util.UUID.randomUUID();
        port.online.add(player);
        FakeAITool proxy = (FakeAITool) MCAgentsToolAdapter.create(FakeAITool.class, new MyBackpacksTool(port));

        assertEquals(MyBackpacksTool.NAME, proxy.getName());
        assertEquals(BackpackTools.CATEGORIES, proxy.getCategories());
        assertEquals(MyBackpacksTool.format(List.of()),
                proxy.execute(Map.of(), new FakeAccount("player", player.toString())).join());
        assertEquals(BackpackTools.NOT_A_PLAYER, proxy.execute(Map.of(), "junk").join());
    }

    @Test
    void refusesALoaderWithoutMCAgents() {
        assertThrows(ClassNotFoundException.class,
            () -> MCAgentsToolAdapter.loadToolInterface(new ClassLoader(getClass().getClassLoader()) { }));
    }
}
