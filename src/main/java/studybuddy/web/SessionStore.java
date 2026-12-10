package studybuddy.web;

import java.security.SecureRandom;
import studybuddy.Question;
import studybuddy.User;

/**
 * Logged-in browser sessions, kept in a plain array with a counter.
 * Each session remembers its user, the quiz in progress and the last
 * AI-generated draft questions.
 */
public class SessionStore {

        /** One browser session. */
    public static class Session {
        final String token;
        final User user;
        Question[] quiz;
        char[] answers;
        String quizSubject;
        boolean quizTimed;
        boolean quizReview;
        Question[] drafts;

        // ---- new: chat memory ----
        String[] chat = new String[10];   // last 10 lines of the conversation
        int chatCount;

        Session(String token, User user) {
            this.token = token;
            this.user = user;
        }

        // ---- new: save one line of the chat ----
        void addChat(String line) {
            if (chatCount == chat.length) {          // full: drop the oldest
                for (int i = 1; i < chatCount; i++) {
                    chat[i - 1] = chat[i];
                }
                chatCount--;
            }
            chat[chatCount++] = line;
        }
    }


    private static final int MAX_SESSIONS = 200;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Session[] sessions = new Session[MAX_SESSIONS];
    private int count = 0;

    /** Creates a session for a user and returns it. Oldest session is dropped if full. */
    public synchronized Session create(User user) {
        if (count == MAX_SESSIONS) {
            removeAt(0);
        }
        byte[] bytes = new byte[18];
        RANDOM.nextBytes(bytes);
        String token = "";
        for (int i = 0; i < bytes.length; i++) {
            token += String.format("%02x", bytes[i]);
        }
        Session s = new Session(token, user);
        sessions[count++] = s;
        return s;
    }

    /** @return the session for this token, or null */
    public synchronized Session find(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        for (int i = 0; i < count; i++) {
            if (sessions[i].token.equals(token)) {
                return sessions[i];
            }
        }
        return null;
    }

    /** Removes the session with this token (log out). */
    public synchronized void remove(String token) {
        for (int i = 0; i < count; i++) {
            if (sessions[i].token.equals(token)) {
                removeAt(i);
                return;
            }
        }
    }

    /** Removes every session of a deleted user. */
    public synchronized void removeUser(String username) {
        for (int i = count - 1; i >= 0; i--) {
            if (sessions[i].user.getUsername().equalsIgnoreCase(username)) {
                removeAt(i);
            }
        }
    }

    private void removeAt(int index) {
        for (int i = index; i < count - 1; i++) {
            sessions[i] = sessions[i + 1];
        }
        sessions[--count] = null;
    }
}
