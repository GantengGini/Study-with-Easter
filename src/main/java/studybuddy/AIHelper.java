package studybuddy;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

/**
 * The ONLY class that talks to the AI service. Every AI feature in the app
 * calls {@link #ask(String)}.
 *
 * - Reads API_KEY, API_URL and MODEL from config.txt (the key is never in the source code).
 * - Sends the request with java.net.HttpURLConnection.
 * - Builds and parses JSON with String methods only (indexOf, substring, charAt).
 * - Throws AIServiceException when the key or the internet is unavailable.
 * - Logs every reply to data/ai_log.txt.
 *
 * The request uses the OpenAI-compatible "chat completions" format, which is
 * supported by Z.AI (GLM), ILMU and most other providers.
 */
public class AIHelper {

    public static final String LOG_FILE = FileManager.DATA_DIR + "/ai_log.txt";
    private static final String DEFAULT_URL = "https://api.ilmu.ai/v1/chat/completions";
    private static final String DEFAULT_MODEL = "ilmu-glm-5.3-flash";
    private static final String PLACEHOLDER_KEY = "PASTE_YOUR_API_KEY_HERE";

    private static final String SYSTEM_PROMPT =
            "You are StudywithEaster, a friendly and accurate study assistant for Malaysian secondary school students preparing for SPM. "
            + "Your answers are shown in a text console, so reply in plain text only: "
            + "no Markdown, no tables, no ** or # symbols. Keep answers concise.";

    private String apiKey = "";
    private String apiUrl = DEFAULT_URL;
    private String model = DEFAULT_MODEL;
    private String currentUser = "guest";

    /**
     * Creates the helper and reads settings from the config file.
     *
     * @param configPath path to config.txt
     */
    public AIHelper(String configPath) {
        loadConfig(configPath);
    }

    /**
     * Reads KEY=VALUE lines from config.txt. Lines starting with # are comments.
     */
    private void loadConfig(String configPath) {
        if (!new File(configPath).exists()) {
            return;
        }
        String[] lines = FileManager.readLines(configPath);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = line.substring(0, eq).trim().toUpperCase();
            String value = line.substring(eq + 1).trim();
            switch (key) {
                case "API_KEY":
                    apiKey = value;
                    break;
                case "API_URL":
                    if (!value.isEmpty()) {
                        apiUrl = value;
                    }
                    break;
                case "MODEL":
                    if (!value.isEmpty()) {
                        model = value;
                    }
                    break;
                default:
                    // Unknown settings are ignored.
                    break;
            }
        }
    }

    /**
     * @return true if an API key was found in config.txt
     */
    public boolean isConfigured() {
        return !apiKey.isEmpty() && !apiKey.equals(PLACEHOLDER_KEY);
    }

    public String getModel() {
        return model;
    }

    /**
     * Records who is logged in, so the AI log shows which user saw each reply.
     *
     * @param username current user
     */
    public void setCurrentUser(String username) {
        this.currentUser = username;
    }

    /**
     * Sends a prompt to the AI and returns its text reply.
     *
     * @param prompt the question or instruction for the AI
     * @return the AI's reply as plain text
     * @throws AIServiceException if there is no API key, no internet, a timeout,
     *                            or the server returns an error
     */
    public String ask(String prompt) throws AIServiceException {
        if (!isConfigured()) {
            throw new AIServiceException("no API key found in config.txt (see README.md for setup).");
        }

        String requestBody = buildRequestJson(prompt);
        HttpURLConnection conn = null;
        try {
            URL url = URI.create(apiUrl).toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(90000);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setDoOutput(true);

            try (OutputStream out = conn.getOutputStream()) {
                out.write(requestBody.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            boolean ok = status >= 200 && status < 300;
            String response = readAll(ok ? conn.getInputStream() : conn.getErrorStream());

            if (!ok) {
                String message = extractJsonString(response, "\"message\"");
                if (message == null) {
                    message = shorten(response, 200);
                }
                if (status == 401 || status == 403) {
                    throw new AIServiceException("the API key was rejected (HTTP " + status + "): " + message);
                }
                throw new AIServiceException("the AI server returned HTTP " + status + ": " + message);
            }

            String reply = extractReply(response);
            if (reply == null || reply.trim().isEmpty()) {
                throw new AIServiceException("the AI reply was empty or could not be read.");
            }
            reply = reply.trim();
            logReply(prompt, reply);
            return reply;

        } catch (UnknownHostException e) {
            throw new AIServiceException("no internet connection (cannot reach " + e.getMessage() + ").");
        } catch (SocketTimeoutException e) {
            throw new AIServiceException("the AI service took too long to respond.");
        } catch (IllegalArgumentException e) {
            throw new AIServiceException("API_URL in config.txt is not a valid URL.");
        } catch (IOException e) {
            throw new AIServiceException("network error (" + e.getMessage() + ").");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * Builds the JSON request body by joining Strings (no JSON library).
     */
    private String buildRequestJson(String prompt) {
        return "{"
                + "\"model\":\"" + escapeJson(model) + "\","
                + "\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + escapeJson(SYSTEM_PROMPT) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + escapeJson(prompt) + "\"}"
                + "],"
                + "\"temperature\":0.7,"
                + "\"stream\":false"
                + "}";
    }

    /**
     * Escapes special characters so text can be placed inside a JSON string.
     *
     * @param text raw text
     * @return escaped text
     */
    public static String escapeJson(String text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    /**
     * Finds the assistant's text in a chat-completions response:
     * {"choices":[{"message":{"role":"assistant","content":"...text..."}}]}
     *
     * @param json full response body
     * @return the reply text, or null if not found
     */
    public static String extractReply(String json) {
        int choices = json.indexOf("\"choices\"");
        int from = choices >= 0 ? choices : 0;
        int message = json.indexOf("\"message\"", from);
        if (message >= 0) {
            from = message;
        }
        // "\"content\"" (with the opening quote) does not match "reasoning_content".
        String reply = extractJsonString(json.substring(from), "\"content\"");
        if (reply == null) {
            return null;
        }
        return removeThinking(reply);
    }

    /**
     * Some reasoning models put their thinking inside &lt;think&gt;...&lt;/think&gt;.
     * This removes that part so only the final answer is shown.
     */
    private static String removeThinking(String reply) {
        int end = reply.indexOf("</think>");
        if (reply.trim().startsWith("<think>") && end >= 0) {
            return reply.substring(end + "</think>".length());
        }
        return reply;
    }

    /**
     * Finds "key": "value" in JSON text and returns the decoded value.
     *
     * @param json      JSON text
     * @param quotedKey key including quotes, e.g. "\"content\""
     * @return the string value, or null if missing or not a string
     */
    public static String extractJsonString(String json, String quotedKey) {
        int keyIndex = json.indexOf(quotedKey);
        if (keyIndex < 0) {
            return null;
        }
        int colon = json.indexOf(':', keyIndex + quotedKey.length());
        if (colon < 0) {
            return null;
        }
        int i = colon + 1;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        if (i >= json.length() || json.charAt(i) != '"') {
            return null; // value is null, a number or an object
        }
        return readJsonString(json, i);
    }

    /**
     * Reads a JSON string starting at its opening quote and decodes escape sequences.
     */
    private static String readJsonString(String json, int quoteIndex) {
        StringBuilder sb = new StringBuilder();
        int i = quoteIndex + 1;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                switch (next) {
                    case 'n':
                        sb.append('\n');
                        break;
                    case 't':
                        sb.append('\t');
                        break;
                    case 'r':
                    case 'b':
                    case 'f':
                        break;
                    case 'u':
                        if (i + 5 < json.length()) {
                            String hex = json.substring(i + 2, i + 6);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                            } catch (NumberFormatException e) {
                                sb.append('?');
                            }
                            i += 4;
                        }
                        break;
                    default:
                        sb.append(next); // \" \\ \/
                }
                i += 2;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    /** Reads a whole input stream as UTF-8 text. */
    private static String readAll(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    /** Shortens long text for error messages. */
    private static String shorten(String text, int max) {
        text = text.trim();
        if (text.length() <= max) {
            return text;
        }
        return text.substring(0, max) + "...";
    }

    /**
     * Appends the prompt and the reply shown to the user to data/ai_log.txt.
     */
    private void logReply(String prompt, String reply) {
        String entry = "[" + FileManager.now() + "] user=" + currentUser + " model=" + model + "\n"
                + "PROMPT: " + prompt.replace("\n", " ") + "\n"
                + "REPLY:\n" + reply + "\n"
                + "------------------------------------------------------------";
        FileManager.appendText(LOG_FILE, entry);
    }
}
