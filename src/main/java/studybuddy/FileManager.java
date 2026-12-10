package studybuddy;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Utility class for all text-file input and output.
 * Every data file is a plain .txt file with one record per line and fields
 * separated by the '|' character (see README.md for each file format).
 */
public class FileManager {

    /** Folder that holds all data files. */
    public static final String DATA_DIR = "data";

    /** Folder that holds generated reports. */
    public static final String REPORT_DIR = "reports";

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    /**
     * Creates a folder if it does not exist yet.
     *
     * @param path folder path
     */
    public static void ensureDirectory(String path) {
        File dir = new File(path);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    /**
     * Reads every line of a text file into a plain String array.
     * The array grows manually (no ArrayList) and is trimmed to the exact size.
     *
     * @param path file to read
     * @return the lines, or an empty array if the file does not exist or cannot be read
     */
    public static String[] readLines(String path) {
        File file = new File(path);
        if (!file.exists()) {
            return new String[0];
        }
        String[] lines = new String[32];
        int count = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (count == lines.length) {
                    // Array is full: copy into a bigger array.
                    String[] bigger = new String[lines.length * 2];
                    for (int i = 0; i < count; i++) {
                        bigger[i] = lines[i];
                    }
                    lines = bigger;
                }
                lines[count] = line;
                count++;
            }
        } catch (IOException e) {
            System.out.println("Warning: could not read " + path + " (" + e.getMessage() + ")");
        }
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = lines[i];
        }
        return result;
    }

    /**
     * Overwrites a file with the first {@code count} lines of the array.
     *
     * @param path  file to write
     * @param lines lines to write
     * @param count number of lines used in the array
     * @return true if the file was saved
     */
    public static boolean writeLines(String path, String[] lines, int count) {
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(path, false), StandardCharsets.UTF_8))) {
            for (int i = 0; i < count; i++) {
                writer.println(lines[i]);
            }
            return true;
        } catch (IOException e) {
            System.out.println("Error: could not save " + path + " (" + e.getMessage() + ")");
            return false;
        }
    }

    /**
     * Overloaded version that writes one block of text (used for reports).
     *
     * @param path    file to write
     * @param content full text content
     * @return true if the file was saved
     */
    public static boolean writeLines(String path, String content) {
        String[] lines = content.split("\n", -1);
        return writeLines(path, lines, lines.length);
    }

    /**
     * Appends text to the end of a file (used for the AI log).
     *
     * @param path file to append to
     * @param text text to append
     */
    public static void appendText(String path, String text) {
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(path, true), StandardCharsets.UTF_8))) {
            writer.println(text);
        } catch (IOException e) {
            System.out.println("Warning: could not write to " + path + " (" + e.getMessage() + ")");
        }
    }

    /**
     * Makes a single-line field safe to store: removes the '|' separator and line breaks.
     *
     * @param value raw text
     * @return cleaned text (never null)
     */
    public static String clean(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", "/").replace("\r", " ").replace("\n", " ").trim();
    }

    /**
     * Encodes multi-line text so it fits on one line: '\' becomes "\\",
     * a new line becomes "\n" and '|' becomes "/".
     *
     * @param text multi-line text
     * @return encoded single-line text
     */
    public static String encodeMultiline(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\").replace("\r", "").replace("\n", "\\n").replace("|", "/");
    }

    /**
     * Reverses {@link #encodeMultiline(String)}.
     *
     * @param text encoded text
     * @return original multi-line text
     */
    public static String decodeMultiline(String text) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(i + 1);
                if (next == 'n') {
                    sb.append('\n');
                } else {
                    sb.append(next);
                }
                i += 2;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    /**
     * @return current date and time as "yyyy-MM-dd HH:mm"
     */
    public static String now() {
        return LocalDateTime.now().format(DATE_TIME);
    }

    /**
     * @return current date and time for file names, e.g. "20261207_153000"
     */
    public static String fileStamp() {
        return LocalDateTime.now().format(FILE_STAMP);
    }
}
