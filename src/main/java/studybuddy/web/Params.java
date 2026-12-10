package studybuddy.web;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;

/**
 * Form parameters (name=value&amp;name2=value2) stored in two parallel plain
 * arrays with a counter.
 */
public class Params {

    private static final int MAX_PARAMS = 40;

    private final String[] names = new String[MAX_PARAMS];
    private final String[] values = new String[MAX_PARAMS];
    private int count = 0;

    /**
     * @param encoded URL-encoded text from a query string or request body
     */
    public Params(String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return;
        }
        String[] pairs = encoded.split("&");
        for (int i = 0; i < pairs.length && count < MAX_PARAMS; i++) {
            int eq = pairs[i].indexOf('=');
            if (eq <= 0) {
                continue;
            }
            names[count] = decode(pairs[i].substring(0, eq));
            values[count] = decode(pairs[i].substring(eq + 1));
            count++;
        }
    }

    private static String decode(String text) {
        try {
            return URLDecoder.decode(text, "UTF-8");
        } catch (UnsupportedEncodingException | IllegalArgumentException e) {
            return "";
        }
    }

    /** @return the value, or "" if the parameter is missing */
    public String get(String name) {
        for (int i = 0; i < count; i++) {
            if (names[i].equals(name)) {
                return values[i];
            }
        }
        return "";
    }

    /** @return the value as an int, or {@code fallback} if it is not a number */
    public int getInt(String name, int fallback) {
        try {
            return Integer.parseInt(get(name).trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
