package io.github.mcvalac.mcbackpack.common.central;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.text.ErrorText;
import io.github.mcvalac.mcbackpack.api.db.BackpackLockedException;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.common.db.StoredAccount;

import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Stores backpacks on the MCEngine <em>central server</em>, one REST deployment every game
 * server of a network points at (see {@code central_server} in the settings).
 * <p>
 * All routes are under {@code /api/mcbackpack}. An issued key signs each request, the master key is a
 * bearer token. The
 * server never returns the stored password hash: reads report a boolean {@code hasPassword}
 * flag instead, which is mapped onto a non-verifiable {@link #REMOTE_PWD_SENTINEL sentinel}
 * so callers can detect protection without the hash ever leaving the server.
 * </p>
 */
public class MCBackpackCentral implements IMCBackpackDB {

    /**
     * Stands in for the password hash of a protected backpack. It is no valid hash, so a
     * local check can never match it; {@link #checkPwd(String, String)} asks the server.
     */
    private static final String REMOTE_PWD_SENTINEL = "remote-protected";

    /** Default backpack size returned when the server omits it. */
    private static final int DEFAULT_SIZE = 27;

    private static final String PREFIX = "/api/mcbackpack";
    private static final String BACKPACKS = PREFIX + "/backpacks";

    private final CentralHttpClient client;

    /**
     * Creates the backend from the {@code central_server} block of the settings.
     *
     * @param url            base URL of the central server.
     * @param token          an issued {@code mcc_} key of the server, or its master key.
     * @param timeoutSeconds per-request HTTP timeout, in seconds.
     * @throws IllegalArgumentException When the URL or the token is missing or must not be used.
     */
    public MCBackpackCentral(String url, String token, int timeoutSeconds) {
        if (url == null || url.isBlank() || token == null || token.isBlank()) {
            throw new IllegalArgumentException("central_server.url and central_server.token must both be set");
        }
        this.client = new CentralHttpClient(url, token, Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 10));
    }

    @Override
    public CompletableFuture<BackpackData> open(String uuid) {
        return call("GET", path(uuid, ""), null).thenApply(r -> r == null || !r.has("uuid") ? null : backpack(r));
    }

    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size, Account owner) {
        JsonObject body = owner == null ? new JsonObject() : owner(owner);
        body.addProperty("uuid", uuid);
        body.addProperty("texture", texture);
        body.addProperty("size", size);
        return client.write("POST", BACKPACKS, body);
    }

    /**
     * Calls {@code PUT /api/mcbackpack/backpacks/{uuid}/owner}, which records the owner only
     * when the backpack has none.
     */
    @Override
    public CompletableFuture<Boolean> claim(String uuid, Account owner) {
        if (owner == null) {
            return CompletableFuture.completedFuture(false);
        }
        return call("PUT", path(uuid, "/owner"), owner(owner)).thenApply(r -> flag(r, "claimed"));
    }

    /**
     * Calls {@code GET /api/mcbackpack/accounts/{type}/{uuid}/backpacks?limit=}, which answers
     * {@code {"backpacks":[...]}} in the shape {@link #open(String)} reads.
     */
    @Override
    public CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit) {
        if (owner == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        String path = PREFIX + "/accounts/" + owner.type() + "/" + owner.uuid()
                + "/backpacks?limit=" + Math.max(1, limit);
        return call("GET", path, null).thenApply(r -> {
            List<BackpackData> found = new ArrayList<>();
            if (r != null && r.has("backpacks") && r.get("backpacks").isJsonArray()) {
                for (JsonElement item : r.getAsJsonArray("backpacks")) {
                    if (item.isJsonObject() && item.getAsJsonObject().has("uuid")) {
                        found.add(backpack(item.getAsJsonObject()));
                    }
                }
            }
            return found;
        });
    }

    @Override
    public CompletableFuture<Void> setPwd(String uuid, String rawPassword) {
        return client.write("PUT", path(uuid, "/password"), field("rawPassword", rawPassword));
    }

    @Override
    public CompletableFuture<Boolean> checkPwd(String uuid, String inputRaw) {
        return call("POST", path(uuid, "/password/verify"), field("rawPassword", inputRaw))
                .thenApply(r -> flag(r, "valid"));
    }

    @Override
    public CompletableFuture<Boolean> deletePwd(String uuid, String inputRaw) {
        JsonObject body = inputRaw == null ? new JsonObject() : field("rawPassword", inputRaw);
        if (inputRaw == null) {
            body.addProperty("force", true);
        }
        return call("DELETE", path(uuid, "/password"), body).thenApply(r -> flag(r, "success"));
    }

    @Override
    public CompletableFuture<BackpackData> lock(String uuid, String holder) {
        return client.send("POST", path(uuid, "/lock"), lockBody(holder)).thenApply(response -> {
            if (response.statusCode() == 404) {
                return null;
            }
            if (response.statusCode() == 409) {
                throw new BackpackLockedException(uuid);
            }
            JsonObject answer = response.statusCode() / 100 == 2 ? parse(response.body()) : null;
            if (answer == null || !answer.has("backpack")) {
                throw refused("lock", uuid, response);
            }
            return backpack(answer.getAsJsonObject("backpack"));
        });
    }

    @Override
    public CompletableFuture<Boolean> renew(String uuid, String holder) {
        JsonObject body = lockBody(holder);
        body.addProperty("renew", true);
        return held("POST", uuid, "/lock", body);
    }

    @Override
    public CompletableFuture<Void> unlock(String uuid, String holder) {
        return held("DELETE", uuid, "/lock", field("server_id", holder)).thenApply(freed -> null);
    }

    @Override
    public CompletableFuture<Boolean> save(String uuid, String contentBase64, String holder) {
        JsonObject body = field("contents", contentBase64);
        body.addProperty("server_id", holder);
        body.addProperty("release", true);
        return held("PUT", uuid, "/contents", body);
    }

    /** Calls {@code DELETE /api/mcbackpack/backpacks/{uuid}} with the holder of the lock. */
    @Override
    public CompletableFuture<Boolean> delete(String uuid, String holder) {
        return held("DELETE", uuid, "", field("server_id", holder));
    }

    private static JsonObject lockBody(String holder) {
        JsonObject body = field("server_id", holder);
        body.addProperty("stale_seconds", LOCK_STALE_SECONDS);
        return body;
    }

    /** Sends a request only the holder of the lock may make; false when it is another's or there is no backpack. */
    private CompletableFuture<Boolean> held(String method, String uuid, String route, JsonObject body) {
        return client.send(method, path(uuid, route), body).thenApply(response -> {
            int status = response.statusCode();
            if (status / 100 != 2 && status != 404 && status != 409) {
                throw refused(method + " " + route, uuid, response);
            }
            return status / 100 == 2;
        });
    }

    private static IllegalStateException refused(String what, String uuid, HttpResponse<String> response) {
        return new IllegalStateException("The central server refused " + what + " of backpack " + uuid
                + " with status " + response.statusCode() + ": " + response.body());
    }

    @Override
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        return client.write("PUT", path(uuid, "/texture"), field("texture", texture));
    }

    /**
     * The central backend is remote and therefore subject to cold boots and transient
     * outages, so it must be liveness-polled before backpacks are served.
     */
    @Override
    public boolean isRemote() {
        return true;
    }

    @Override
    public CompletableFuture<Boolean> healthCheck() {
        return client.checkHealth().handle((ok, error) -> error == null);
    }

    @Override
    public void close() {
        client.close();
    }

    /**
     * Sends a request and answers the JSON object of a 2xx reply, or {@code null} on any
     * transport error or other status. Failures are logged, never thrown, so a
     * lookup during an outage finds nothing instead of failing.
     */
    private CompletableFuture<JsonObject> call(String method, String path, JsonObject body) {
        return client.send(method, path, body).thenApply(response -> {
            int status = response.statusCode();
            if (status / 100 == 2) {
                return parse(response.body());
            }
            if (status != 404) {
                System.err.println("[MCBackpack Central] " + method + " " + path + " failed with status " + status
                        + ": " + response.body());
            }
            return null;
        }).exceptionally(error -> {
            System.err.println("[MCBackpack Central] " + method + " " + path + " request error: "
                    + ErrorText.of(error));
            return null;
        });
    }

    private static JsonObject parse(String body) {
        try {
            JsonElement element = JsonParser.parseString(body);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Maps one backpack object from the server, which never carries the password hash. */
    private static BackpackData backpack(JsonObject r) {
        return new BackpackData(
                r.get("uuid").getAsString(),
                string(r, "textureValue", ""),
                flag(r, "hasPassword") ? REMOTE_PWD_SENTINEL : null,
                present(r, "size") ? r.get("size").getAsInt() : DEFAULT_SIZE,
                string(r, "contents", null),
                StoredAccount.read(string(r, "accountType", null), string(r, "accountUuid", null)));
    }

    /** The identifier comes from an item, so it is encoded: it must not name another route. */
    private static String path(String uuid, String route) {
        return BACKPACKS + "/" + URLEncoder.encode(uuid, StandardCharsets.UTF_8) + route;
    }

    private static JsonObject field(String key, String value) {
        JsonObject body = new JsonObject();
        body.addProperty(key, value);
        return body;
    }

    private static JsonObject owner(Account owner) {
        JsonObject body = field("accountType", owner.type());
        body.addProperty("accountUuid", owner.uuid().toString());
        return body;
    }

    private static boolean present(JsonObject json, String key) {
        return json != null && json.has(key) && !json.get(key).isJsonNull();
    }

    private static boolean flag(JsonObject json, String key) {
        return present(json, key) && json.get(key).getAsBoolean();
    }

    private static String string(JsonObject json, String key, String fallback) {
        return present(json, key) ? json.get(key).getAsString() : fallback;
    }
}
