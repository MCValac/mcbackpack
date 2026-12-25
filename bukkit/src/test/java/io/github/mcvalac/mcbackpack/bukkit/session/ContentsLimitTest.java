package io.github.mcvalac.mcbackpack.bukkit.session;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContentsLimitTest {

    private final List<String> back = new ArrayList<>();
    private final ContentsLimit<String> limit = new ContentsLimit<>(
            slots -> Stream.of(slots).filter(Objects::nonNull).map(ContentsLimitTest::write).collect(Collectors.joining()),
            ContentsLimitTest::write);

    private static String write(String item) {
        if (item.equals("bad")) {
            throw new IllegalStateException("cannot be written");
        }
        return item;
    }

    @Test
    void theLargestItemsAreHandedBackUntilTheRestFits() {
        assertEquals("aabbb", limit.fit(new String[] {"aa", null, "dddddd", "bbb", "cccc"}, 6, back::add));
        assertEquals(List.of("dddddd", "cccc"), back);
    }

    @Test
    void whatFitsStaysAndWhatCannotBeWrittenDoesNot() {
        assertEquals("aabbb", limit.fit(new String[] {"aa", "bbb"}, 5, back::add));
        assertEquals(List.of(), back);
        assertEquals("aabbb", limit.fit(new String[] {"aa", "bad", "bbb"}, 5, back::add));
        assertEquals(List.of("bad"), back);
    }
}
