package com.videogamelibrary.ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

final class ConsoleInput {
    private final Scanner scanner = new Scanner(System.in);

    String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    String readRequired(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isBlank()) {
                return value;
            }
            System.out.println("A value is required.");
        }
    }

    String readOptional(String prompt) {
        String value = readLine(prompt);
        return value.isBlank() ? null : value;
    }

    int readInt(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException exception) {
                System.out.println("Enter a whole number.");
            }
        }
    }

    long readLong(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException exception) {
                System.out.println("Enter a whole number.");
            }
        }
    }

    LocalDate readDate(String prompt, LocalDate defaultValue) {
        while (true) {
            String value = readLine(prompt + " [" + defaultValue + "]: ");
            if (value.isBlank()) {
                return defaultValue;
            }
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException exception) {
                System.out.println("Enter a date in YYYY-MM-DD format.");
            }
        }
    }

    LocalTime readTime(String prompt, LocalTime defaultValue) {
        while (true) {
            String value = readLine(prompt + " [" + defaultValue + "]: ");
            if (value.isBlank()) {
                return defaultValue;
            }
            try {
                return LocalTime.parse(value);
            } catch (DateTimeParseException exception) {
                System.out.println("Enter a time in HH:MM format.");
            }
        }
    }

    LocalTime readOptionalTime(String prompt, LocalTime currentValue) {
        while (true) {
            String defaultText = currentValue == null ? "blank" : currentValue.toString();
            String value = readLine(prompt + " [" + defaultText + ", '-' to clear]: ");
            if (value.isBlank()) {
                return currentValue;
            }
            if (value.equals("-")) {
                return null;
            }
            try {
                return LocalTime.parse(value);
            } catch (DateTimeParseException exception) {
                System.out.println("Enter a time in HH:MM format, or '-' to clear it.");
            }
        }
    }

    BigDecimal readRating() {
        while (true) {
            String value = readLine("Rating 0-10 (leave blank for none): ");
            if (value.isBlank()) {
                return null;
            }
            try {
                return new BigDecimal(value);
            } catch (NumberFormatException exception) {
                System.out.println("Enter a numeric rating.");
            }
        }
    }

    boolean confirm(String prompt) {
        return readLine(prompt + " (y/N): ").equalsIgnoreCase("y");
    }
}
