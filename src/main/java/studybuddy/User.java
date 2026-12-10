package studybuddy;

/**
 * Abstract parent class for every account in StudyBuddy.
 * Student, Tutor and Admin extend this class and override showMenu(),
 * getRole() and getProfileSummary() so that each role behaves differently
 * (inheritance and polymorphism).
 */
public abstract class User {

    protected String username;
    protected String passwordHash;
    protected String fullName;

    /**
     * @param username     unique login name
     * @param passwordHash hashed password (see {@link #hashPassword(String)})
     * @param fullName     display name
     */
    public User(String username, String passwordHash, String fullName) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
    }

    /** @return "STUDENT", "TUTOR" or "ADMIN" */
    public abstract String getRole();

    /**
     * Shows the role-specific menu until the user logs out.
     *
     * @param ctx shared application objects (data, input, AI)
     */
    public abstract void showMenu(AppContext ctx);

    /** @return the role-specific fifth field stored in users.txt */
    protected abstract String getExtraField();

    /**
     * @return the names of the screens this role can use. The GUI builds its
     *         side menu from this list, so each subclass gets a different menu.
     */
    public abstract String[] getFeatureList();

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    /** @return programme (student), department (tutor) or "Administrator" */
    public String getDetails() {
        return getExtraField();
    }

    /**
     * @return one-line description of the account (subclasses add more detail)
     */
    public String getProfileSummary() {
        return String.format("%-12s %-22s %-8s", username, fullName, getRole());
    }

    /**
     * @param plain password typed by the user
     * @return true if it matches the stored password
     */
    public boolean checkPassword(String plain) {
        return passwordHash.equals(hashPassword(plain));
    }

    /**
     * Replaces the password.
     *
     * @param plain new password in plain text (only the hash is stored)
     */
    public void setPassword(String plain) {
        this.passwordHash = hashPassword(plain);
    }

    /**
     * Turns a password into a hash so passwords are not saved as plain text.
     * This is a simple demonstration hash, not production-grade security.
     *
     * @param plain password
     * @return hexadecimal hash
     */
    public static String hashPassword(String plain) {
        String salted = "StudyBuddy#" + plain;
        long hash = 7;
        for (int i = 0; i < salted.length(); i++) {
            hash = hash * 31 + salted.charAt(i);
        }
        return Long.toHexString(hash);
    }

    /**
     * Checks that a username has 3-20 letters, digits or underscores.
     *
     * @param username username to check
     * @throws InvalidInputException if the username is not valid
     */
    public static void validateUsername(String username) throws InvalidInputException {
        if (username.length() < 3 || username.length() > 20) {
            throw new InvalidInputException("username must be 3 to 20 characters long.");
        }
        for (int i = 0; i < username.length(); i++) {
            char c = username.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_') {
                throw new InvalidInputException("username may only contain letters, digits and '_'.");
            }
        }
    }

    /**
     * Checks that a password has at least 6 characters and no '|' character.
     *
     * @param password password to check
     * @throws InvalidInputException if the password is not valid
     */
    public static void validatePassword(String password) throws InvalidInputException {
        if (password.length() < 6) {
            throw new InvalidInputException("password must be at least 6 characters long.");
        }
        if (password.indexOf('|') >= 0) {
            throw new InvalidInputException("password cannot contain the '|' character.");
        }
    }

    /**
     * Lets any logged-in user change their own password (shared by all roles).
     *
     * @param ctx shared application objects
     */
    protected void changePassword(AppContext ctx) {
        InputHelper in = ctx.getInput();
        String current = in.readLine("Current password: ");
        String newPassword = in.readLine("New password (min 6 characters): ");
        String again = in.readLine("Type the new password again: ");
        try {
            ctx.getService().changePassword(this, current, newPassword, again);
            System.out.println("Password changed successfully.");
        } catch (StudyBuddyException e) {
            AppContext.printError(e);
        }
    }

    /**
     * @return one line for users.txt: role|username|passwordHash|fullName|extra
     */
    public String toFileString() {
        return getRole() + "|" + username + "|" + passwordHash + "|"
                + FileManager.clean(fullName) + "|" + FileManager.clean(getExtraField());
    }

    /**
     * Creates the correct subclass (Student, Tutor or Admin) from one line of users.txt.
     *
     * @param line the line to parse
     * @return the user object
     * @throws InvalidInputException if the line is badly formatted or the role is unknown
     */
    public static User fromFileString(String line) throws InvalidInputException {
        String[] p = line.split("\\|", -1);
        if (p.length < 5) {
            throw new InvalidInputException("expected 5 fields but found " + p.length);
        }
        switch (p[0]) {
            case "STUDENT":
                return new Student(p[1], p[2], p[3], p[4]);
            case "TUTOR":
                return new Tutor(p[1], p[2], p[3], p[4]);
            case "ADMIN":
                return new Admin(p[1], p[2], p[3]);
            default:
                throw new InvalidInputException("unknown role '" + p[0] + "'");
        }
    }
}
