package io.github.mcvalac.mcbackpack.common.central;

import com.sun.net.httpserver.HttpServer;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcvalac.mcbackpack.api.db.BackpackLockedException;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs {@link MCBackpackCentral} against a local HTTP stub of the central server. */
class MCBackpackCentralTest {

    private static final String ID = "6f1c0d3e-2a4b-4c5d-8e9f-001122334455";
    private static final Account OWNER = Account.player(UUID.fromString("00000000-0000-0000-0000-000000000001"));

    private HttpServer server;
    private MCBackpackCentral central;
    private volatile int status = 200;
    private volatile String reply = "{}";
    private volatile String request;
    private volatile String token;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            token = exchange.getRequestHeaders().getFirst("Authorization");
            request = exchange.getRequestMethod() + " " + exchange.getRequestURI() + " "
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        central = new MCBackpackCentral("http://127.0.0.1:" + server.getAddress().getPort() + "/", "t", 5);
    }

    @AfterEach
    void stop() {
        central.close();
        server.stop(0);
    }

    @Test
    void aBackpackIsReadWithoutItsHash() {
        reply = "{\"uuid\":\"" + ID + "\",\"textureValue\":\"tex\",\"hasPassword\":true,\"size\":54,"
                + "\"contents\":\"abc\",\"accountType\":\"player\",\"accountUuid\":\"" + OWNER.uuid() + "\"}";

        BackpackData data = central.open(ID).join();

        assertEquals("GET /api/mcbackpack/backpacks/" + ID + " ", request);
        assertEquals("Bearer t", token);
        assertEquals("tex", data.getTexture());
        assertEquals(54, data.getSize());
        assertEquals("abc", data.getContent());
        assertTrue(data.isLocked());
        assertEquals(OWNER, data.getOwner().orElseThrow());
    }

    @Test
    void anUnknownBackpackIsNull() {
        status = 404;
        assertNull(central.open(ID).join());
        assertFalse(central.claim(ID, OWNER).join());
        assertTrue(central.listByAccount(OWNER, 5).join().isEmpty());
        assertEquals("GET /api/mcbackpack/accounts/player/" + OWNER.uuid() + "/backpacks?limit=5 ", request);
    }

    @Test
    void changesUseTheirRoutes() {
        central.create(ID, "tex", 9, OWNER).join();
        assertEquals("POST /api/mcbackpack/backpacks {\"accountType\":\"player\",\"accountUuid\":\"" + OWNER.uuid()
                + "\",\"uuid\":\"" + ID + "\",\"texture\":\"tex\",\"size\":9}", request);
        central.setTexture(ID, "tex").join();
        assertEquals("PUT /api/mcbackpack/backpacks/" + ID + "/texture {\"texture\":\"tex\"}", request);
        central.setPwd(ID, "secret").join();
        assertEquals("PUT /api/mcbackpack/backpacks/" + ID + "/password {\"rawPassword\":\"secret\"}", request);

        reply = "{\"valid\":true,\"success\":true}";
        assertTrue(central.checkPwd(ID, "secret").join());
        assertEquals("POST /api/mcbackpack/backpacks/" + ID + "/password/verify {\"rawPassword\":\"secret\"}", request);
        assertTrue(central.deletePwd(ID, null).join());
        assertEquals("DELETE /api/mcbackpack/backpacks/" + ID + "/password {\"force\":true}", request);
    }

    @Test
    void contentsAreWrittenUnderTheLock() {
        String route = "/api/mcbackpack/backpacks/" + ID;
        reply = "{\"backpack\":{\"uuid\":\"" + ID + "\",\"size\":9,\"contents\":\"abc\"}}";
        assertEquals("abc", central.lock(ID, "a").join().getContent());
        assertEquals("POST " + route + "/lock {\"server_id\":\"a\",\"stale_seconds\":120}", request);
        assertTrue(central.renew(ID, "a").join());
        assertEquals("POST " + route + "/lock {\"server_id\":\"a\",\"stale_seconds\":120,\"renew\":true}", request);
        assertTrue(central.save(ID, "abc", "a").join());
        assertEquals("PUT " + route + "/contents {\"contents\":\"abc\",\"server_id\":\"a\",\"release\":true}", request);
        assertTrue(central.delete(ID, "a").join());
        assertEquals("DELETE " + route + " {\"server_id\":\"a\"}", request);
        central.unlock(ID, "a").join();
        assertEquals("DELETE " + route + "/lock {\"server_id\":\"a\"}", request);

        status = 409;
        assertInstanceOf(BackpackLockedException.class,
                assertThrows(CompletionException.class, () -> central.lock(ID, "a").join()).getCause());
        assertFalse(central.renew(ID, "a").join());
        assertFalse(central.save(ID, "abc", "a").join());
        assertFalse(central.delete(ID, "a").join());
        status = 404;
        assertNull(central.lock(ID, "a").join());
    }

    @Test
    void anAddressInPlainTextIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new MCBackpackCentral("http://example.com", "t", 5));
    }

    @Test
    void aRefusedChangeFails() {
        status = 500;
        assertThrows(CompletionException.class, () -> central.save(ID, "abc", "a").join());
        assertThrows(CompletionException.class, () -> central.lock(ID, "a").join());
        assertThrows(CompletionException.class, () -> central.renew(ID, "a").join());
        for (int refused : new int[] {404, 500}) {
            status = refused;
            assertThrows(CompletionException.class, () -> central.create(ID, "tex", 9, OWNER).join());
            assertThrows(CompletionException.class, () -> central.setPwd(ID, "secret").join());
            assertThrows(CompletionException.class, () -> central.setTexture(ID, "tex").join());
        }
    }

    @Test
    void aFailedReadOrPasswordCheckIsNeverAYes() {
        for (int refused : new int[] {401, 404, 500}) {
            status = refused;
            reply = "{\"valid\":true,\"success\":true,\"claimed\":true,\"uuid\":\"" + ID + "\"}";
            assertNull(central.open(ID).join());
            assertFalse(central.checkPwd(ID, "secret").join());
            assertFalse(central.deletePwd(ID, "secret").join());
            assertFalse(central.claim(ID, OWNER).join());
        }
    }

    @Test
    void aSaveIsNotLostSilentlyWhenTheServerIsGone() {
        server.stop(0);
        assertThrows(CompletionException.class, () -> central.save(ID, "abc", "a").join());
        assertThrows(CompletionException.class, () -> central.create(ID, "tex", 9, OWNER).join());
        assertNull(central.open(ID).join());
    }

    @Test
    void theOwnerIsClaimedAndTheAccountListed() {
        reply = "{\"claimed\":true}";
        assertTrue(central.claim(ID, OWNER).join());
        assertEquals("PUT /api/mcbackpack/backpacks/" + ID + "/owner {\"accountType\":\"player\",\"accountUuid\":\""
                + OWNER.uuid() + "\"}", request);
        reply = "{\"backpacks\":[{\"uuid\":\"" + ID + "\",\"textureValue\":\"tex\",\"size\":9}]}";
        BackpackData listed = central.listByAccount(OWNER, 5).join().getFirst();
        assertEquals(9, listed.getSize());
        assertFalse(listed.isLocked());
    }

    @Test
    void aForgedIdentifierStaysInItsPlace() {
        central.open("../x?y").join();
        assertEquals("GET /api/mcbackpack/backpacks/..%2Fx%3Fy ", request);
    }

    @Test
    void healthFollowsTheServer() {
        assertTrue(central.healthCheck().join());
        status = 503;
        assertFalse(central.healthCheck().join());
    }

    @Test
    void urlAndTokenAreRequired() {
        assertThrows(IllegalArgumentException.class, () -> new MCBackpackCentral("", "t", 5));
        assertThrows(IllegalArgumentException.class, () -> new MCBackpackCentral("http://localhost", " ", 5));
    }
}
