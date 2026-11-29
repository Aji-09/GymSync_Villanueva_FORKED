package com.group3.gymsync.util;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.regex.Pattern;

public final class InputValidator {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern CONTACT_CHARS_PATTERN =
            Pattern.compile("^[0-9+\\-()\\s]{7,20}$");

    private InputValidator() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static String normalizeOptional(String value) {
        return isBlank(value) ? null : value.trim();
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static int requirePositive(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero.");
        }
        return value;
    }

    public static int requireNonNegative(int value, String fieldName) {
        if (value < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative.");
        }
        return value;
    }

    public static String requireOneOf(String value, Set<String> allowedValues, String fieldName) {
        String normalized = requireNonBlank(value, fieldName);
        if (!allowedValues.contains(normalized)) {
            throw new IllegalArgumentException(fieldName + " must be one of " + allowedValues + ".");
        }
        return normalized;
    }

    public static boolean isValidEmail(String email) {
        return !isBlank(email) && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static String validateOptionalEmail(String email) {
        String normalized = normalizeOptional(email);
        if (normalized != null && !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Invalid email format.");
        }
        return normalized;
    }

    public static boolean isValidContactNumber(String contactNumber) {
        if (isBlank(contactNumber)) {
            return false;
        }
        String trimmed = contactNumber.trim();
        if (!CONTACT_CHARS_PATTERN.matcher(trimmed).matches()) {
            return false;
        }
        long digitCount = trimmed.chars().filter(Character::isDigit).count();
        return digitCount >= 7 && digitCount <= 15;
    }

    public static String validateOptionalContactNumber(String contactNumber) {
        String normalized = normalizeOptional(contactNumber);
        if (normalized != null && !isValidContactNumber(normalized)) {
            throw new IllegalArgumentException("Invalid contact number format.");
        }
        return normalized;
    }

    public static LocalDate parseIsoDate(String dateText, String fieldName) {
        String normalized = requireNonBlank(dateText, fieldName);
        try {
            return LocalDate.parse(normalized);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(fieldName + " must use YYYY-MM-DD format.", e);
        }
    }

    public static void validateDateRange(String startDateText, String endDateText) {
        LocalDate start = parseIsoDate(startDateText, "Start date");
        LocalDate end = parseIsoDate(endDateText, "End date");
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }
    }
}
