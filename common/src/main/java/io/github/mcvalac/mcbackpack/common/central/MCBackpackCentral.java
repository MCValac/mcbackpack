package io.github.mcvalac.mcbackpack.common.central;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Central REST server implementation of the {@link IMCBackpackDB} interface.
 * <p>
 * Instead of talking to a database directly, this backend calls the MCBackpack
 * <em>central server</em> — a single REST deployment that owns all backpack data for a
 * network of game servers. Every server on the network points at the same deployment
 * (see {@code central_server} in {@code config.yml}), which keeps backpacks consistent
 * across servers.
 * </p>
 * <p>
 * All routes are versioned under {@code /v1} and authenticated with a bearer token. The
 * server never returns the stored password hash: reads report a boolean {@code hasPassword}
 * flag instead, which is mapped onto a non-verifiable {@link #REMOTE_PWD_SENTINEL sentinel}
 * so callers can detect protection without the hash ever leaving the server.
 * </p>
 */
public class MCBackpackCentral implements IMCBackpackDB {

    /**
     * Non-empty, deliberately non-verifiable placeholder used as the password hash when the
     * central server reports a backpack is protected. The real hash is never sent to the
     * client; this sentinel only lets callers detect that a password exists
     * ({@link BackpackData#isLocked()} / {@link BackpackData#getPwdHash()}). It contains no
     * {@code '$'}, so a local hash verifier can never match it — remote verification must go
     * through {@link #checkPwd(String, String)}.
     */
    private static final String REMOTE_PWD_SENTINEL = "remote-protected";

    /** Default backpack size returned when the server omits it. */
    private static final int DEFAULT_SIZE = 27;

    /** Unauthenticated liveness endpoint exposed by the central server. */
    private static final String HEALTH_PATH = "/health";

    private final String baseUrl;
    private final String token;
    private final Duration requestTimeout;
    private final HttpClient httpClient;

    /**
     * Creates the central-server backend from the resolved {@code central_server} config.
     *
     * @param url            base URL of the central server, without a trailing slash.
     * @param token          bearer token matching the server's {@code SERVER_API_TOKEN}.
     * @param timeoutSeconds per-request HTTP timeout, in seconds.
     */
    public MCBackpackCentral(String url, String token, int timeoutSeconds) {
        this.baseUrl = stripTrailingSlash(url);
        this.token = token == null ? "" : token;
        this.requestTimeout = Duration.ofSeconds(timeoutSeconds > 0 ? timeoutSeconds : 10);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(this.requestTimeout)
                .build();

        if (this.baseUrl.isEmpty() || this.token.isEmpty()) {
            System.err.println("[MCBackpack Central] Missing central_server.url or central_server.token in config.yml. "
                    + "The central backend cannot reach the server until both are set.");
        }
    }

    private static String stripTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private boolean isConfigured() {
        return !baseUrl.isEmpty() && !token.isEmpty();
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(requestTimeout)
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
    }

    private static HttpRequest.BodyPublisher body(JsonObject payload) {
        return HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8);
    }

    /**
     * Sends a request and returns the parsed JSON body on a 2xx response, or {@code null}
     * on any transport error or non-2xx status. Failures are logged, never thrown, so a
     * transient central-server outage degrades gracefully instead of breaking gameplay.
     */
    private CompletableFuture<JsonObject> sendForJson(HttpRequest req) {
        return httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    int status = response.statusCode();
                    if (status >= 200 && status < 300) {
                        return parseJson(response.body());
                    }
                    if (status != 404) {
                        System.err.println("[MCBackpack Central] " + req.method() + " " + req.uri()
                                + " failed with status " + status + ": " + response.body());
                    }
                    return null;
                })
                .exceptionally(ex -> {
                    System.err.println("[MCBackpack Central] " + req.method() + " " + req.uri()
                            + " request error: " + ex.getMessage());
                    return null;
                });
    }

    private static JsonObject parseJson(String body) {
        try {
            JsonElement element = JsonParser.parseString(body);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static boolean flag(JsonObject json, String key) {
        return json != null
                && json.has(key)
                && !json.get(key).isJsonNull()
                && json.get(key).getAsBoolean();
    }

    private static String string(JsonObject json, String key, String fallback) {
        return json != null && json.has(key) && !json.get(key).isJsonNull()
                ? json.get(key).getAsString()
                : fallback;
    }

    private static int integer(JsonObject json, String key, int fallback) {
        return json != null && json.has(key) && !json.get(key).isJsonNull()
                ? json.get(key).getAsInt()
                : fallback;
    }

    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size) {
        if (!isConfigured()) {
            return CompletableFuture.completedFuture(null);
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("uuid", uuid);
        payload.addProperty("texture", texture);
        payload.addProperty("size", size);
        HttpRequest req = request("/v1/backpacks").POST(body(payload)).build();
        return sendForJson(req).thenAccept(r -> { });
    }

    @Override
    public CompletableFuture<BackpackData> open(String uuid, String playerUuid) {
        if (!isConfigured()) {
            return CompletableFuture.completedFuture(null);
        }
        HttpRequest req = request("/v1/backpacks/" + uuid).GET().build();
        return sendForJson(req).thenApply(r -> {
            if (r == null || !r.has("uuid")) {
                return null;
            }
            return read(r);
        });
    }

    /**
     * Creates the backpack with its owner as {@code accountType} and {@code accountUuid};
     * a central server that does not know the two fields ignores them.
     */
    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size, Account owner) {
        if (!isConfigured()) {
            return CompletableFuture.completedFuture(null);
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("uuid", uuid);
        payload.addProperty("texture", texture);
        payload.addProperty("size", size);
        if (owner != null) {
            payload.addProperty("accountType", owner.type());
            payload.addProperty("accountUuid", owner.uuid());
        }
        HttpRequest req = request("/v1/backpacks").POST(body(payload)).build();
        return sendForJson(req).thenAccept(r -> { });
    }

    /**
     * Calls {@code PUT /v1/backpacks/{uuid}/owner}, which records the owner only when the
     * backpack has none. A server without the route answers 404, read as "not claimed".
     */
    @Override
    public CompletableFuture<Boolean> claim(String uuid, Account owner) {
        if (!isConfigured() || owner == null) {
            return CompletableFuture.completedFuture(false);
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("accountType", owner.type());
        payload.addProperty("accountUuid", owner.uuid());
        HttpRequest req = request("/v1/backpacks/" + uuid + "/owner").PUT(body(payload)).build();
        return sendForJson(req).thenApply(r -> flag(r, "claimed"));
    }

    /**
     * Calls {@code GET /v1/accounts/{type}/{uuid}/backpacks?limit=}, which answers
     * {@code {"backpacks":[...]}} in the shape {@code GET /v1/backpacks/{uuid}} uses. A server
     * without the route answers 404, read as no backpacks.
     */
    @Override
    public CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit) {
        if (!isConfigured() || owner == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        String path = "/v1/accounts/" + encode(owner.type()) + "/" + encode(owner.uuid())
                + "/backpacks?limit=" + Math.max(1, limit);
        HttpRequest req = request(path).GET().build();
        return sendForJson(req).thenApply(r -> {
            List<BackpackData> found = new ArrayList<>();
            if (r != null && r.has("backpacks") && r.get("backpacks").isJsonArray()) {
                JsonArray items = r.getAsJsonArray("backpacks");
                for (JsonElement item : items) {
                    if (item.isJsonObject() && item.getAsJsonObject().has("uuid")) {
                        found.add(read(item.getAsJsonObject()));
                    }
                }
            }
            return found;
        });
    }

    /**
     * Maps one backpack object from the server, which never carries the password hash.
     */
    private static BackpackData read(JsonObject r) {
        boolean hasPassword = flag(r, "hasPassword");
        return new BackpackData(
                r.get("uuid").getAsString(),
                string(r, "textureValue", ""),
                hasPassword ? REMOTE_PWD_SENTINEL : null,
                integer(r, "size", DEFAULT_SIZE),
                string(r, "contents", null),
                Account.ofNullable(string(r, "accountType", null), string(r, "accountUuid", null))
        );
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    @Override
    public CompletableFuture<Void> setPwd(String uuid, String rawPassword) {
        if (!isConfigured()) {
            return CompletableFuture.completedFuture(null);
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("rawPassword", rawPassword);
        HttpRequest req = request("/v1/backpacks/" + uuid + "/password").PUT(body(payload)).build();
        return sendForJson(req).thenAccept(r -> { });
    }

    @Override
    public CompletableFuture<Boolean> checkPwd(String uuid, String inputRaw) {
        if (!isConfigured()) {
            return CompletableFuture.completedFuture(false);
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("rawPassword", inputRaw);
        HttpRequest req = request("/v1/backpacks/" + uuid + "/password/verify").POST(body(payload)).build();
        return sendForJson(req).thenApply(r -> flag(r, "valid"));
    }

    @Override
    public CompletableFuture<Void> changePwd(String uuid, String newRaw) {
        return setPwd(uuid, newRaw);
    }

    @Override
    public CompletableFuture<Boolean> deletePwd(String uuid, String inputRaw) {
        if (!isConfigured()) {
            return CompletableFuture.completedFuture(false);
        }
        JsonObject payload = new JsonObject();
        if (inputRaw != null) {
            payload.addProperty("rawPassword", inputRaw);
        } else {
            payload.addProperty("force", true);
        }
        HttpRequest req = request("/v1/backpacks/" + uuid + "/password")
                .method("DELETE", body(payload))
                .build();
        return sendForJson(req).thenApply(r -> flag(r, "success"));
    }

    @Override
    public CompletableFuture<Void> save(String uuid, String contentBase64, String playerUuid) {
        if (!isConfigured()) {
            return CompletableFuture.completedFuture(null);
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("contents", contentBase64);
        HttpRequest req = request("/v1/backpacks/" + uuid + "/contents").PUT(body(payload)).build();
        return sendForJson(req).thenAccept(r -> { });
    }

    @Override
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        if (!isConfigured()) {
            return CompletableFuture.completedFuture(null);
        }
        JsonObject payload = new JsonObject();
        payload.addProperty("texture", texture);
        HttpRequest req = request("/v1/backpacks/" + uuid + "/texture").PUT(body(payload)).build();
        return sendForJson(req).thenAccept(r -> { });
    }

    /**
     * The central backend is remote and therefore subject to cold boots and transient
     * outages, so it must be liveness-polled before backpacks are served.
     */
    @Override
    public boolean isRemote() {
        return true;
    }

    /**
     * Probes the central server's unauthenticated {@code /health} endpoint. Any 2xx response
     * means the server is up; a connection error, timeout, or non-2xx status means it is not
     * reachable yet (for example, still cold-booting). Never completes exceptionally.
     */
    @Override
    public CompletableFuture<Boolean> healthCheck() {
        if (!isConfigured()) {
            return CompletableFuture.completedFuture(false);
        }
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + HEALTH_PATH))
                .timeout(requestTimeout)
                .header("Accept", "application/json")
                .GET()
                .build();
        return httpClient.sendAsync(req, HttpResponse.BodyHandlers.discarding())
                .thenApply(response -> {
                    int status = response.statusCode();
                    return status >= 200 && status < 300;
                })
                .exceptionally(ex -> false);
    }

    @Override
    public void close() {
        // HttpClient manages its own resources; nothing to release explicitly.
    }
}
