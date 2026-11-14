package io.github.mcvalac.mcbackpack.common.db.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.api.model.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import org.bson.Document;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * MongoDB implementation of the {@link IMCBackpackDB} interface.
 * <p>
 * Each backpack is stored as one document in the {@code mcbackpacks} collection, keyed by a
 * unique {@code backpack_uuid} index. Every operation runs asynchronously on a dedicated daemon
 * executor so the game thread is never blocked, matching the other backends' async contract.
 * </p>
 */
public class MCBackpackMongoDB implements IMCBackpackDB {

    private static final String PBKDF2_PREFIX = "pbkdf2$";
    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final int PBKDF2_KEY_LENGTH = 256;

    private static final String COLLECTION = "mcbackpacks";
    private static final String FIELD_UUID = "backpack_uuid";
    private static final String FIELD_TEXTURE = "texture_value";
    private static final String FIELD_PWD_HASH = "pwd_hash";
    private static final String FIELD_SIZE = "size";
    private static final String FIELD_CONTENT = "content";
    private static final String FIELD_ACCOUNT_TYPE = "account_type";
    private static final String FIELD_ACCOUNT_UUID = "account_uuid";

    /** The shared collection every owner is registered in, as the SQL backends' accounts table. */
    private static final String ACCOUNTS_COLLECTION = "accounts";
    private static final String FIELD_CREATED_AT = "created_at";
    private static final String FIELD_UPDATED_AT = "updated_at";

    /** The client owning the connection pool. */
    private final MongoClient mongoClient;

    /** The collection holding every backpack document. */
    private final MongoCollection<Document> collection;

    /** The shared accounts collection. */
    private final MongoCollection<Document> accounts;

    /** Dedicated executor running every database operation off the game thread. */
    private final ExecutorService executor;

    /**
     * Creates a MongoDB backend for the given connection string.
     *
     * @param uri    The MongoDB connection URI, e.g. {@code mongodb://localhost:27017}.
     * @param dbName The database name.
     */
    public MCBackpackMongoDB(String uri, String dbName) {
        this.mongoClient = MongoClients.create(uri);
        MongoDatabase database = this.mongoClient.getDatabase(dbName);
        this.collection = database.getCollection(COLLECTION);
        this.accounts = database.getCollection(ACCOUNTS_COLLECTION);
        this.executor = createExecutor();

        this.collection.createIndex(new Document(FIELD_UUID, 1), new IndexOptions().unique(true));
        // A backpack created without an owner lacks the two owner fields; claim() fills
        // them in place the next time an account opens it.
        this.collection.createIndex(Indexes.ascending(FIELD_ACCOUNT_TYPE, FIELD_ACCOUNT_UUID));
        this.accounts.createIndex(Indexes.ascending(FIELD_ACCOUNT_TYPE, FIELD_ACCOUNT_UUID),
                new IndexOptions().unique(true));
    }

    /**
     * Builds the daemon worker pool shared by every operation.
     *
     * @return The executor service.
     */
    private static ExecutorService createExecutor() {
        AtomicInteger counter = new AtomicInteger(1);
        return Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "MCBackpack-MongoDB-" + counter.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size) {
        return runAsync(() -> collection.updateOne(
                Filters.eq(FIELD_UUID, uuid),
                Updates.combine(
                        Updates.setOnInsert(FIELD_UUID, uuid),
                        Updates.setOnInsert(FIELD_TEXTURE, texture),
                        Updates.setOnInsert(FIELD_SIZE, size)
                ),
                new UpdateOptions().upsert(true)));
    }

    @Override
    public CompletableFuture<BackpackData> open(String uuid) {
        return supplyAsync(null, () -> {
            Document doc = collection.find(Filters.eq(FIELD_UUID, uuid)).first();
            if (doc == null) {
                return null;
            }
            return read(doc);
        });
    }

    @Override
    public CompletableFuture<Void> create(String uuid, String texture, int size, Account owner) {
        if (owner == null) {
            return create(uuid, texture, size);
        }
        return runAsync(() -> {
            ensureAccount(owner);
            collection.updateOne(
                    Filters.eq(FIELD_UUID, uuid),
                    Updates.combine(
                            Updates.setOnInsert(FIELD_UUID, uuid),
                            Updates.setOnInsert(FIELD_TEXTURE, texture),
                            Updates.setOnInsert(FIELD_SIZE, size),
                            Updates.setOnInsert(FIELD_ACCOUNT_TYPE, owner.type()),
                            Updates.setOnInsert(FIELD_ACCOUNT_UUID, owner.uuid())
                    ),
                    new UpdateOptions().upsert(true));
        });
    }

    @Override
    public CompletableFuture<Boolean> claim(String uuid, Account owner) {
        if (owner == null) {
            return CompletableFuture.completedFuture(false);
        }
        // Filters.eq(field, null) also matches a document that lacks the field.
        return supplyAsync(false, () -> {
            ensureAccount(owner);
            return collection.updateOne(
                    Filters.and(Filters.eq(FIELD_UUID, uuid), Filters.eq(FIELD_ACCOUNT_TYPE, null)),
                    Updates.combine(
                            Updates.set(FIELD_ACCOUNT_TYPE, owner.type()),
                            Updates.set(FIELD_ACCOUNT_UUID, owner.uuid())
                    )).getModifiedCount() > 0;
        });
    }

    /**
     * Registers an account in the shared {@code accounts} collection when it is missing,
     * with the same fields as the SQL backends' {@code accounts} table.
     *
     * @param owner The account.
     */
    private void ensureAccount(Account owner) {
        Date now = new Date();
        accounts.updateOne(
                Filters.and(Filters.eq(FIELD_ACCOUNT_TYPE, owner.type()), Filters.eq(FIELD_ACCOUNT_UUID, owner.uuid())),
                Updates.combine(
                        Updates.setOnInsert(FIELD_ACCOUNT_TYPE, owner.type()),
                        Updates.setOnInsert(FIELD_ACCOUNT_UUID, owner.uuid()),
                        Updates.setOnInsert(FIELD_CREATED_AT, now),
                        Updates.setOnInsert(FIELD_UPDATED_AT, now)
                ),
                new UpdateOptions().upsert(true));
    }

    @Override
    public CompletableFuture<List<BackpackData>> listByAccount(Account owner, int limit) {
        if (owner == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        return supplyAsync(List.of(), () -> {
            List<BackpackData> found = new ArrayList<>();
            for (Document doc : collection
                    .find(Filters.and(Filters.eq(FIELD_ACCOUNT_TYPE, owner.type()),
                            Filters.eq(FIELD_ACCOUNT_UUID, owner.uuid())))
                    .sort(Sorts.ascending("_id"))
                    .limit(Math.max(1, limit))) {
                found.add(read(doc));
            }
            return found;
        });
    }

    /**
     * Reads a backpack document, owner included.
     *
     * @param doc The document.
     * @return The backpack.
     */
    private static BackpackData read(Document doc) {
        return new BackpackData(
                doc.getString(FIELD_UUID),
                doc.getString(FIELD_TEXTURE),
                doc.getString(FIELD_PWD_HASH),
                doc.get(FIELD_SIZE) instanceof Number number ? number.intValue() : 27,
                doc.getString(FIELD_CONTENT),
                Account.ofNullable(doc.getString(FIELD_ACCOUNT_TYPE), doc.getString(FIELD_ACCOUNT_UUID))
        );
    }

    @Override
    public CompletableFuture<BackpackData> open(String uuid, String playerUuid) {
        // MongoDB implementation does not currently use player tracking, redirect to base
        return open(uuid);
    }

    @Override
    public CompletableFuture<Void> setPwd(String uuid, String rawPassword) {
        return runAsync(() -> {
            String saltedHash = generateSaltedHash(rawPassword);
            collection.updateOne(Filters.eq(FIELD_UUID, uuid), Updates.set(FIELD_PWD_HASH, saltedHash));
        });
    }

    @Override
    public CompletableFuture<Boolean> checkPwd(String uuid, String inputRaw) {
        return supplyAsync(false, () -> {
            Document doc = collection.find(Filters.eq(FIELD_UUID, uuid)).first();
            if (doc == null) {
                return false;
            }
            String storedHash = doc.getString(FIELD_PWD_HASH);
            if (storedHash == null) {
                return true;
            }
            return verifyPassword(inputRaw, storedHash);
        });
    }

    @Override
    public CompletableFuture<Void> changePwd(String uuid, String newRaw) {
        return setPwd(uuid, newRaw);
    }

    @Override
    public CompletableFuture<Boolean> deletePwd(String uuid, String inputRaw) {
        return supplyAsync(false, () -> {
            Document doc = collection.find(Filters.eq(FIELD_UUID, uuid)).first();
            if (doc == null) {
                return false;
            }
            String storedHash = doc.getString(FIELD_PWD_HASH);
            if (storedHash != null && inputRaw != null && !verifyPassword(inputRaw, storedHash)) {
                return false;
            }
            collection.updateOne(Filters.eq(FIELD_UUID, uuid), Updates.set(FIELD_PWD_HASH, null));
            return true;
        });
    }

    @Override
    public CompletableFuture<Void> save(String uuid, String contentBase64) {
        return runAsync(() -> collection.updateOne(
                Filters.eq(FIELD_UUID, uuid), Updates.set(FIELD_CONTENT, contentBase64)));
    }

    @Override
    public CompletableFuture<Void> save(String uuid, String contentBase64, String playerUuid) {
        // MongoDB implementation does not currently use player tracking, redirect to base
        return save(uuid, contentBase64);
    }

    @Override
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        return runAsync(() -> collection.updateOne(
                Filters.eq(FIELD_UUID, uuid), Updates.set(FIELD_TEXTURE, texture)));
    }

    @Override
    public void close() {
        if (mongoClient != null) {
            mongoClient.close();
        }
        executor.shutdown();
    }

    /**
     * Runs a side-effecting database action on the worker pool, logging and swallowing failures
     * so the game server keeps running.
     *
     * @param action The action to run.
     * @return A future completing when the action finishes.
     */
    private CompletableFuture<Void> runAsync(Runnable action) {
        return CompletableFuture.runAsync(() -> {
            try {
                action.run();
            } catch (RuntimeException e) {
                e.printStackTrace();
            }
        }, executor);
    }

    /**
     * Runs a value-returning database query on the worker pool, resolving to {@code fallback}
     * when the query fails so callers never see an exceptional future for reads.
     *
     * @param fallback The value returned on failure.
     * @param supplier The query to run.
     * @param <T>      The result type.
     * @return A future of the query result, or {@code fallback} on failure.
     */
    private <T> CompletableFuture<T> supplyAsync(T fallback, Supplier<T> supplier) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return supplier.get();
            } catch (RuntimeException e) {
                e.printStackTrace();
                return fallback;
            }
        }, executor);
    }

    private String generateSaltedHash(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);

            KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_LENGTH);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = skf.generateSecret(spec).getEncoded();

            return PBKDF2_PREFIX + PBKDF2_ITERATIONS + "$" +
                    Base64.getEncoder().encodeToString(salt) + "$" +
                    Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash password", e);
        }
    }

    private boolean verifyPassword(String inputRaw, String storedHash) {
        try {
            if (storedHash.startsWith(PBKDF2_PREFIX)) {
                String[] parts = storedHash.split("\\$");
                if (parts.length != 4) return false;
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expected = Base64.getDecoder().decode(parts[3]);

                KeySpec spec = new PBEKeySpec(inputRaw.toCharArray(), salt, iterations, PBKDF2_KEY_LENGTH);
                SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                byte[] actual = skf.generateSecret(spec).getEncoded();
                return MessageDigest.isEqual(actual, expected);
            }

            if (!storedHash.contains("$")) return false;
            String[] parts = storedHash.split("\\$");
            if (parts.length != 2) return false;
            String salt = parts[0];
            String expectedHex = parts[1];

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] actual = digest.digest((salt + inputRaw).getBytes(StandardCharsets.UTF_8));
            byte[] expected = hexToBytes(expectedHex);
            return expected != null && MessageDigest.isEqual(actual, expected);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private byte[] hexToBytes(String hex) {
        if (hex.length() % 2 != 0) return null;
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < hex.length(); i += 2) {
            int high = Character.digit(hex.charAt(i), 16);
            int low = Character.digit(hex.charAt(i + 1), 16);
            if (high < 0 || low < 0) return null;
            bytes[i / 2] = (byte) ((high << 4) + low);
        }
        return bytes;
    }
}
