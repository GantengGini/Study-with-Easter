package studybuddy.web;

import studybuddy.AIHelper;

/**
 * Builds JSON text with plain String methods (no JSON library), in the same
 * style as AIHelper.
 */
public final class Json {

    private Json() {
    }

    /** @return a quoted, escaped JSON string (or null) */
    public static String str(String text) {
        if (text == null) {
            return "null";
        }
        return "\"" + AIHelper.escapeJson(text) + "\"";
    }

    /** @return a JSON number */
    public static String num(double value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        return String.format("%.1f", value);
    }

    /** @return true or false */
    public static String bool(boolean value) {
        return value ? "true" : "false";
    }

    /**
     * Builds an object from alternating keys and raw JSON values.
     * Example: obj("name", str("Ali"), "age", num(20)).
     */
    public static String obj(String... keysAndValues) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i + 1 < keysAndValues.length; i += 2) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(str(keysAndValues[i])).append(':').append(keysAndValues[i + 1]);
        }
        return sb.append('}').toString();
    }

    /** @return a JSON array made from the first {@code count} raw JSON values */
    public static String arr(String[] items, int count) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(items[i]);
        }
        return sb.append(']').toString();
    }

    /** @return a JSON array of strings */
    public static String strings(String[] items) {
        String[] quoted = new String[items.length];
        for (int i = 0; i < items.length; i++) {
            quoted[i] = str(items[i]);
        }
        return arr(quoted, quoted.length);
    }
}
