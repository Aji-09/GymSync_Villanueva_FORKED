package com.group3.gymsync.util;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class IDGenerator {
    private static final String CODE_ALPHABET = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int RANDOM_SUFFIX_LENGTH = 6;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final SecureRandom RANDOM = new SecureRandom();

    private IDGenerator() {
    }

    public static String generateMemberCode() {
        return generateCode("MEM");
    }

    public static String generateMembershipCode() {
        return generateCode("MSH");
    }

    public static String generatePaymentCode() {
        return generateCode("PAY");
    }

    public static String generateCode(String prefix) {
        String normalizedPrefix = InputValidator.requireNonBlank(prefix, "prefix").toUpperCase();
        String datePart = LocalDate.now().format(DATE_FORMAT);
        StringBuilder suffix = new StringBuilder(RANDOM_SUFFIX_LENGTH);
        for (int i = 0; i < RANDOM_SUFFIX_LENGTH; i++) {
            int idx = RANDOM.nextInt(CODE_ALPHABET.length());
            suffix.append(CODE_ALPHABET.charAt(idx));
        }
        return normalizedPrefix + "-" + datePart + "-" + suffix;
    }
}
