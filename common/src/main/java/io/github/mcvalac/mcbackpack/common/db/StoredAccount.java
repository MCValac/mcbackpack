package io.github.mcvalac.mcbackpack.common.db;

import io.github.mcengine.mclibs.api.account.Account;

import java.util.UUID;

/**
 * Reads the owner stored with a backpack.
 */
public final class StoredAccount {

    private StoredAccount() {
    }

    /**
     * Reads a stored pair, which is absent on a backpack created without an owner.
     *
     * @param type The stored {@code account_type}; may be null.
     * @param uuid The stored {@code account_uuid}; may be null.
     * @return The account, or null when either part is missing or malformed, so one bad row
     *         never keeps a backpack from opening.
     */
    public static Account read(String type, String uuid) {
        if (type == null || uuid == null) {
            return null;
        }
        try {
            return new Account(type, UUID.fromString(uuid));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
