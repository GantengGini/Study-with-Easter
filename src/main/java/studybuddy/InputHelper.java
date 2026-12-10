package studybuddy;

import java.util.Scanner;

/**
 * Wraps a Scanner and validates every piece of keyboard input so that
 * invalid input never crashes the program.
 */
public class InputHelper {

    private final Scanner scanner;

    /**
     * @param scanner Scanner reading from System.in
     */
    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    /**
     * Shows a prompt and reads one line. If the input stream ends
     * (e.g. Ctrl+D), the program exits politely; data is already saved.
     *
     * @param prompt text shown to the user
     * @return the trimmed line
     */
    public String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            System.out.println();
            System.out.println("Input ended. All data has already been saved. Goodbye!");
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }

    /**
     * Reads a line that must not be empty; asks again until it is valid.
     *
     * @param prompt text shown to the user
     * @return non-empty text
     */
    public String readNonEmpty(String prompt) {
        String text = readLine(prompt);
        while (text.isEmpty()) {
            System.out.println("This field cannot be empty. Please try again.");
            text = readLine(prompt);
        }
        return text;
    }

    /**
     * Converts text to an int and checks that it is within a range.
     *
     * @param text text typed by the user
     * @param min  smallest allowed value
     * @param max  largest allowed value
     * @return the number
     * @throws InvalidInputException if the text is not a number or is out of range
     */
    public static int parseIntInRange(String text, int min, int max) throws InvalidInputException {
        int value;
        try {
            value = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("'" + text + "' is not a whole number.");
        }
        if (value < min || value > max) {
            throw new InvalidInputException("please enter a number from " + min + " to " + max + ".");
        }
        return value;
    }

    /**
     * Reads a whole number in the range [min, max]; asks again until valid.
     *
     * @param prompt text shown to the user
     * @param min    smallest allowed value
     * @param max    largest allowed value
     * @return a valid number
     */
    public int readInt(String prompt, int min, int max) {
        while (true) {
            try {
                return parseIntInRange(readLine(prompt), min, max);
            } catch (InvalidInputException e) {
                System.out.println("Invalid input: " + e.getMessage());
            }
        }
    }

    /**
     * Reads a single letter that must be one of the allowed letters (case-insensitive).
     *
     * @param prompt  text shown to the user
     * @param allowed allowed letters in upper case, e.g. "ABCD"
     * @return the upper-case letter
     */
    public char readLetter(String prompt, String allowed) {
        while (true) {
            String text = readLine(prompt).toUpperCase();
            if (text.length() == 1 && allowed.indexOf(text.charAt(0)) >= 0) {
                return text.charAt(0);
            }
            System.out.println("Invalid input: please type one of " + allowed + ".");
        }
    }

    /**
     * Asks a yes/no question.
     *
     * @param prompt question text
     * @return true for yes, false for no
     */
    public boolean confirm(String prompt) {
        char answer = readLetter(prompt, "YN");
        return answer == 'Y';
    }

    /** Waits until the user presses Enter. */
    public void pause() {
        readLine("\nPress Enter to continue...");
    }
}
