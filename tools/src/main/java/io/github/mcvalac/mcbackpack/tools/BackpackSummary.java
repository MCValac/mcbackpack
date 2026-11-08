package io.github.mcvalac.mcbackpack.tools;

import java.util.List;

/**
 * What a tool may tell the AI about one backpack.
 *
 * @param uuid      The backpack's identifier.
 * @param size      The number of slots.
 * @param locked    Whether a password protects it.
 * @param usedSlots The slots holding an item, or {@link #HIDDEN} when the backpack is locked.
 * @param items     One line per item type, such as {@code 12 x diamond}; empty when locked.
 */
public record BackpackSummary(String uuid, int size, boolean locked, int usedSlots, List<String> items) {

    /** The {@code usedSlots} value of a locked backpack, whose contents stay private. */
    public static final int HIDDEN = -1;

    /**
     * Copies the item lines.
     */
    public BackpackSummary {
        items = items == null ? List.of() : List.copyOf(items);
    }

    /**
     * Builds the summary of a locked backpack, which reveals no contents.
     *
     * @param uuid The backpack's identifier.
     * @param size The number of slots.
     * @return The summary.
     */
    public static BackpackSummary locked(String uuid, int size) {
        return new BackpackSummary(uuid, size, true, HIDDEN, List.of());
    }
}
