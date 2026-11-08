package io.github.mcvalac.mcbackpack.tools;

import java.util.Map;

/**
 * Reads the arguments an AI passed, which arrive as loosely typed JSON values.
 */
final class Arguments {

    /**
     * Prevents instantiation: this class holds static readers only.
     */
    private Arguments() {
    }

    /**
     * Reads a text argument.
     *
     * @param arguments The arguments.
     * @param name      The argument name.
     * @return The trimmed text, or an empty string when it is missing or blank.
     */
    static String text(Map<String, Object> arguments, String name) {
        Object value = arguments.get(name);
        return value == null ? "" : value.toString().trim();
    }

    /**
     * Reads a whole-number argument, kept within a range.
     *
     * @param arguments The arguments.
     * @param name      The argument name.
     * @param fallback  The value when it is missing or not a number.
     * @param min       The smallest value allowed.
     * @param max       The largest value allowed.
     * @return The value.
     */
    static int integer(Map<String, Object> arguments, String name, int fallback, int min, int max) {
        Object value = arguments.get(name);
        int parsed = fallback;
        if (value instanceof Number number) {
            parsed = number.intValue();
        } else if (value != null) {
            try {
                parsed = (int) Double.parseDouble(value.toString().trim());
            } catch (NumberFormatException e) {
                parsed = fallback;
            }
        }
        return Math.clamp(parsed, min, max);
    }
}
