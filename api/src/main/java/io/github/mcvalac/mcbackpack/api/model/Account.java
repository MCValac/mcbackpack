package io.github.mcvalac.mcbackpack.api.model;

import java.util.Objects;
import java.util.UUID;

/**
 * The account a backpack belongs to, stored as the {@code account_type} and
 * {@code account_uuid} pair MCEconomy keys its tables by.
 * <p>
 * Without MCIdentity a player is their own account: {@code player} + the player UUID.
 * With MCIdentity bound, the account is the identity the player has equipped:
 * {@code identity} + the identity UUID.
 * </p>
 *
 * @param type The account type: a lowercase letter, then up to 49 lowercase letters,
 *             digits or underscores.
 * @param uuid The account's identifier within its type, at most 36 characters.
 */
public record Account(String type, String uuid) {

    /** The account type of a player who is their own account. */
    public static final String PLAYER = "player";

    /** The account type of an MCIdentity identity. */
    public static final String IDENTITY = "identity";

    /** The longest account type the {@code account_type} column holds. */
    public static final int MAX_TYPE_LENGTH = 50;

    /** The longest identifier the {@code account_uuid} column holds. */
    public static final int MAX_UUID_LENGTH = 36;

    /**
     * Validates both parts.
     *
     * @throws IllegalArgumentException When the type or the identifier is malformed.
     */
    public Account {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(uuid, "uuid");
        if (!isValidType(type)) {
            throw new IllegalArgumentException("Invalid account type: " + type);
        }
        if (uuid.isBlank() || uuid.length() > MAX_UUID_LENGTH) {
            throw new IllegalArgumentException("Invalid account identifier: " + uuid);
        }
    }

    /**
     * Builds the account of a player who is their own account.
     *
     * @param playerUuid The player.
     * @return The {@code player} account.
     */
    public static Account player(UUID playerUuid) {
        return new Account(PLAYER, playerUuid.toString());
    }

    /**
     * Builds the account of an MCIdentity identity.
     *
     * @param identityUuid The identity.
     * @return The {@code identity} account.
     */
    public static Account identity(UUID identityUuid) {
        return new Account(IDENTITY, identityUuid.toString());
    }

    /**
     * Reads a stored pair, which is absent on a backpack created before accounts were
     * recorded.
     *
     * @param type The stored {@code account_type}; may be null.
     * @param uuid The stored {@code account_uuid}; may be null.
     * @return The account, or null when either part is missing or malformed.
     */
    public static Account ofNullable(String type, String uuid) {
        if (type == null || uuid == null || !isValidType(type) || uuid.isBlank() || uuid.length() > MAX_UUID_LENGTH) {
            return null;
        }
        return new Account(type, uuid);
    }

    /**
     * Checks an account type without a regular expression.
     *
     * @param type The candidate type.
     * @return True when it is a lowercase letter followed by up to 49 lowercase letters,
     *         digits or underscores.
     */
    public static boolean isValidType(String type) {
        if (type == null || type.isEmpty() || type.length() > MAX_TYPE_LENGTH) {
            return false;
        }
        char first = type.charAt(0);
        if (first < 'a' || first > 'z') {
            return false;
        }
        for (int i = 1; i < type.length(); i++) {
            char c = type.charAt(i);
            boolean allowed = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_';
            if (!allowed) {
                return false;
            }
        }
        return true;
    }
}
