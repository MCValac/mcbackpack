package io.github.mcvalac.mcbackpack.bukkit.util;

import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

/**
 * Converts items to and from the content a backpack is stored with: the number of slots
 * followed by one object per slot, written with the Bukkit object streams, which every
 * platform has.
 */
public final class InventorySerialization {

    private InventorySerialization() {
    }

    /**
     * Serializes items to the Base64 text a backpack stores.
     *
     * @param items The items (slots may be {@code null}).
     * @return The Base64 text.
     * @throws IOException If an item cannot be serialized.
     */
    public static String toBase64(ItemStack[] items) throws IOException {
        return Base64.getEncoder().encodeToString(toBytes(items));
    }

    /**
     * Reads items back from the Base64 text a backpack stores.
     *
     * @param base64 The stored text; null or empty for a backpack never filled.
     * @return The items (slots may be {@code null}).
     * @throws IOException If the text is not a stored backpack.
     */
    public static ItemStack[] fromBase64(String base64) throws IOException {
        if (base64 == null || base64.isEmpty()) {
            return new ItemStack[0];
        }
        try {
            return fromBytes(Base64.getDecoder().decode(base64));
        } catch (IllegalArgumentException e) {
            throw new IOException(e);
        }
    }

    /**
     * Serializes the given items into a byte array.
     *
     * @param items The items to serialize (slots may be {@code null}).
     * @return The serialized bytes.
     * @throws IOException If an IO error occurs during serialization.
     */
    public static byte[] toBytes(ItemStack[] items) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        try (BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream(outputStream)) {
            dataOutput.writeInt(items.length);
            for (ItemStack item : items) {
                dataOutput.writeObject(item);
            }
        }
        return outputStream.toByteArray();
    }

    /**
     * Deserializes a byte array back into an array of items.
     *
     * @param data The serialized bytes.
     * @return The reconstructed items (slots may be {@code null}).
     * @throws IOException If an IO error occurs during deserialization.
     */
    public static ItemStack[] fromBytes(byte[] data) throws IOException {
        try (BukkitObjectInputStream dataInput = new BukkitObjectInputStream(new ByteArrayInputStream(data))) {
            ItemStack[] items = new ItemStack[dataInput.readInt()];
            for (int i = 0; i < items.length; i++) {
                items[i] = (ItemStack) dataInput.readObject();
            }
            return items;
        } catch (ClassNotFoundException e) {
            throw new IOException(e);
        }
    }
}
