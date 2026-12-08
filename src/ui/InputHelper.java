package ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/** Reads and checks keyboard input. Keeps asking until the value is valid. */
public class InputHelper {
    /** Thrown when the input stream ends, so the program can exit cleanly. */
    public static class EndOfInputException extends RuntimeException {
        public EndOfInputException() {
            super("End of input");
        }
    }

    private final Scanner scanner;

    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new EndOfInputException();
        }
        return scanner.nextLine().trim();
    }

    public String readRequired(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (!s.isEmpty()) {
                return s;
            }
            System.out.println("  A value is required.");
        }
    }

    /** Shows the current value in brackets; pressing Enter keeps it. */
    public String readWithDefault(String label, String current) {
        String s = readLine("  " + label + " [" + (current == null ? "" : current) + "]: ");
        return s.isEmpty() ? current : s;
    }

    public int readPositiveInt(String prompt) {
        while (true) {
            String s = readLine(prompt);
            try {
                int n = Integer.parseInt(s);
                if (n > 0) {
                    return n;
                }
            } catch (NumberFormatException ignored) {
                // fall through
            }
            System.out.println("  Please enter a whole number greater than 0.");
        }
    }

    public BigDecimal readDecimal(String prompt) {
        while (true) {
            String s = readLine(prompt).replace(",", "").replace("$", "");
            try {
                return new BigDecimal(s);
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a number, for example 3.5 or 50000.");
            }
        }
    }

    public LocalDate readDate(String prompt) {
        while (true) {
            String s = readLine(prompt);
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("  Enter the date in YYYY-MM-DD format.");
            }
        }
    }

    public YearMonth readYearMonth(String prompt) {
        while (true) {
            String s = readLine(prompt);
            try {
                return YearMonth.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("  Enter the month in YYYY-MM format, for example 2025-01.");
            }
        }
    }

    public boolean readYesNo(String prompt) {
        String s = readLine(prompt + " (Y/N): ");
        return s.equalsIgnoreCase("y") || s.equalsIgnoreCase("yes");
    }

    public void pause() {
        readLine("\nPress Enter to continue...");
    }
}
