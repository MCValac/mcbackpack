package io.github.mcvalac.mcbackpack.common.db.mongodb;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import io.github.mcvalac.mcbackpack.api.db.BackpackLockedException;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.common.db.StoredAccount;
import io.github.mcvalac.mcbackpack.common.security.PasswordHasher;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * MongoDB implementation of the {@link IMCBackpackDB} interface.
 * <p>
 * Each backpack is stored as one document in the {@code mcbackpacks} collection, keyed by a
 * unique {@code backpack_uuid} index. Every operation runs asynchronously on a dedicated daemon
 * executor so the game thread is never blocked, matching the other backends' async contract.
 * </p>
 */
public class MCBackpackMongoDB implements IMCBackpackDB {

    private static final String COLLECTION = "mcbackpacks";
    private static final String FIELD_UUID = "backpack_uuid";
    private static final String FIELD_TEXTURE = "texture_value";
    private static final String FIELD_PWD_HASH = "pwd_hash";
    private static final String FIELD_SIZE = "size";
    private static final String FIELD_CONTENT = "content";
    private static final String FIELD_LOCK_HOLDER = "lock_holder";
    private static final String FIELD_LOCK_TIME = "lock_time";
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
        return runAsync(() -> {
            List<Bson> fields = new ArrayList<>(List.of(
                    Updates.setOnInsert(FIELD_UUID, uuid),
                    Updates.setOnInsert(FIELD_TEXTURE, texture),
                    Updates.setOnInsert(FIELD_SIZE, size)));
            if (owner != null) {
                ensureAccount(owner);
                fields.add(Updates.setOnInsert(FIELD_ACCOUNT_TYPE, owner.type()));
                fields.add(Updates.setOnInsert(FIELD_ACCOUNT_UUID, owner.uuid().toString()));
            }
            collection.updateOne(Filters.eq(FIELD_UUID, uuid), Updates.combine(fields),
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
                            Updates.set(FIELD_ACCOUNT_UUID, owner.uuid().toString())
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
                Filters.and(Filters.eq(FIELD_ACCOUNT_TYPE, owner.type()), Filters.eq(FIELD_ACCOUNT_UUID, owner.uuid().toString())),
                Updates.combine(
                        Updates.setOnInsert(FIELD_ACCOUNT_TYPE, owner.type()),
                        Updates.setOnInsert(FIELD_ACCOUNT_UUID, owner.uuid().toString()),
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
                            Filters.eq(FIELD_ACCOUNT_UUID, owner.uuid().toString())))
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
                StoredAccount.read(doc.getString(FIELD_ACCOUNT_TYPE), doc.getString(FIELD_ACCOUNT_UUID))
        );
    }

    @Override
    public CompletableFuture<Void> setPwd(String uuid, String rawPassword) {
        return runAsync(() -> change(uuid, FIELD_PWD_HASH, PasswordHasher.hash(rawPassword)));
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
            return PasswordHasher.verify(inputRaw, storedHash);
        });
    }

    @Override
    public CompletableFuture<Boolean> deletePwd(String uuid, String inputRaw) {
        return supplyAsync(false, () -> {
            Document doc = collection.find(Filters.eq(FIELD_UUID, uuid)).first();
            if (doc == null) {
                return false;
            }
            String storedHash = doc.getString(FIELD_PWD_HASH);
            if (storedHash != null && inputRaw != null && !PasswordHasher.verify(inputRaw, storedHash)) {
                return false;
            }
            // Forced, or only while it is still the password that was checked.
            Bson checked = inputRaw == null ? Filters.eq(FIELD_UUID, uuid)
                    : Filters.and(Filters.eq(FIELD_UUID, uuid), Filters.eq(FIELD_PWD_HASH, storedHash));
            return collection.updateOne(checked, Updates.set(FIELD_PWD_HASH, null)).getMatchedCount() > 0;
        });
    }

    @Override
    public CompletableFuture<BackpackData> lock(String uuid, String holder) {
        return CompletableFuture.supplyAsync(() -> {
            Bson stale = Filters.expr(new Document("$lt", List.of("$" + FIELD_LOCK_TIME,
                    new Document("$subtract", List.of("$$NOW", LOCK_STALE_SECONDS * 1000L)))));
            Document locked = collection.findOneAndUpdate(
                    Filters.and(Filters.eq(FIELD_UUID, uuid), Filters.or(Filters.eq(FIELD_LOCK_HOLDER, null),
                            Filters.eq(FIELD_LOCK_HOLDER, holder), stale)),
                    List.of(Updates.set(FIELD_LOCK_HOLDER, holder), Updates.set(FIELD_LOCK_TIME, "$$NOW")),
                    new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
            if (locked == null && collection.countDocuments(Filters.eq(FIELD_UUID, uuid)) > 0) {
                throw new BackpackLockedException(uuid);
            }
            return locked == null ? null : read(locked);
        }, executor);
    }

    @Override
    public CompletableFuture<Boolean> renew(String uuid, String holder) {
        return CompletableFuture.supplyAsync(() -> collection.updateOne(held(uuid, holder),
                List.of(Updates.set(FIELD_LOCK_TIME, "$$NOW"))).getMatchedCount() > 0, executor);
    }

    @Override
    public CompletableFuture<Void> unlock(String uuid, String holder) {
        return runAsync(() -> collection.updateOne(held(uuid, holder), freed()));
    }

    @Override
    public CompletableFuture<Boolean> save(String uuid, String contentBase64, String holder) {
        return CompletableFuture.supplyAsync(() -> collection.updateOne(held(uuid, holder),
                Updates.combine(Updates.set(FIELD_CONTENT, contentBase64), freed())).getMatchedCount() > 0, executor);
    }

    @Override
    public CompletableFuture<Boolean> delete(String uuid, String holder) {
        return CompletableFuture.supplyAsync(() -> collection.deleteOne(held(uuid, holder)).getDeletedCount() > 0, executor);
    }

    private static Bson held(String uuid, String holder) {
        return Filters.and(Filters.eq(FIELD_UUID, uuid), Filters.eq(FIELD_LOCK_HOLDER, holder));
    }

    private static Bson freed() {
        return Updates.combine(Updates.unset(FIELD_LOCK_HOLDER), Updates.unset(FIELD_LOCK_TIME));
    }

    @Override
    public CompletableFuture<Void> setTexture(String uuid, String texture) {
        return runAsync(() -> change(uuid, FIELD_TEXTURE, texture));
    }

    /** Changes one field of a backpack; fails when there is no such backpack. */
    private void change(String uuid, String field, String value) {
        if (collection.updateOne(Filters.eq(FIELD_UUID, uuid), Updates.set(field, value)).getMatchedCount() == 0) {
            throw new IllegalStateException("No backpack " + uuid);
        }
    }

    @Override
    public void close() {
        if (mongoClient != null) {
            mongoClient.close();
        }
        executor.shutdown();
    }

    /**
     * Runs a change on the worker pool.
     *
     * @param action The action to run.
     * @return A future that completes when the action ends, and fails when the action does.
     */
    private CompletableFuture<Void> runAsync(Runnable action) {
        return CompletableFuture.runAsync(action, executor);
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
}
