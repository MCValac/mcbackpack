package io.github.mcvalac.mcbackpack.bukkit.session;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Makes the contents of a backpack fit into the storage by handing the largest items back.
 *
 * @param <T> The item.
 */
final class ContentsLimit<T> {

    private final Function<T[], String> encoder;
    private final Function<T, String> itemEncoder;

    /**
     * Creates the limit.
     *
     * @param encoder     Turns all slots into the stored text; it throws for an item that cannot be written.
     * @param itemEncoder Turns one item into text, to learn its size.
     */
    ContentsLimit(Function<T[], String> encoder, Function<T, String> itemEncoder) {
        this.encoder = encoder;
        this.itemEncoder = itemEncoder;
    }

    /**
     * Encodes the slots, without what does not fit.
     *
     * @param slots     The slots, null for an empty one. The slots of items handed back become null.
     * @param maxLength The longest text that can be stored.
     * @param handBack  Gets every item that is taken out.
     * @return The text to store.
     */
    String fit(T[] slots, int maxLength, Consumer<T> handBack) {
        String contents = encode(slots);
        long[] sizes = null;
        while (contents == null || contents.length() > maxLength) {
            sizes = sizes == null ? sizes(slots) : sizes;
            long excess = contents == null ? 1 : contents.length() - maxLength;
            while (excess > 0) {
                int largest = largest(sizes);
                if (sizes[largest] == 0) {
                    throw new IllegalStateException("Even an empty backpack cannot be stored");
                }
                excess -= sizes[largest];
                sizes[largest] = 0;
                handBack.accept(slots[largest]);
                slots[largest] = null;
            }
            contents = encode(slots);
        }
        return contents;
    }

    private String encode(T[] slots) {
        try {
            return encoder.apply(slots);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** An item that cannot be written counts as the largest. */
    private long[] sizes(T[] slots) {
        long[] sizes = new long[slots.length];
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null) {
                try {
                    sizes[i] = itemEncoder.apply(slots[i]).length();
                } catch (RuntimeException e) {
                    sizes[i] = Integer.MAX_VALUE;
                }
            }
        }
        return sizes;
    }

    private static int largest(long[] sizes) {
        int largest = 0;
        for (int i = 1; i < sizes.length; i++) {
            if (sizes[i] > sizes[largest]) {
                largest = i;
            }
        }
        return largest;
    }
}
