package com.group3.gymsync.util;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UtilHelpersTest {

    @Test
    void idGeneratorProducesPrefixedUniqueCodes() {
        String memberCode = IDGenerator.generateMemberCode();
        String membershipCode = IDGenerator.generateMembershipCode();
        String paymentCode = IDGenerator.generatePaymentCode();

        assertTrue(memberCode.matches("^MEM-\\d{8}-[0-9A-Z]{6}$"));
        assertTrue(membershipCode.matches("^MSH-\\d{8}-[0-9A-Z]{6}$"));
        assertTrue(paymentCode.matches("^PAY-\\d{8}-[0-9A-Z]{6}$"));
        assertNotEquals(memberCode, IDGenerator.generateMemberCode());
        assertThrows(IllegalArgumentException.class, () -> IDGenerator.generateCode("  "));
    }

    @Test
    void inputValidatorValidatesStringsNumbersContactsEmailsAndDates() {
        assertEquals("John Doe", InputValidator.requireNonBlank("  John Doe  ", "Full name"));
        assertNull(InputValidator.normalizeOptional("   "));
        assertEquals("abc", InputValidator.normalizeOptional(" abc "));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.requireNonBlank("", "Full name"));

        assertEquals(5, InputValidator.requirePositive(5, "Duration"));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.requirePositive(0, "Duration"));
        assertEquals(0, InputValidator.requireNonNegative(0, "Fee"));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.requireNonNegative(-1, "Fee"));

        assertEquals("Cash", InputValidator.requireOneOf("Cash", Set.of("Cash", "Card"), "Payment method"));
        assertThrows(IllegalArgumentException.class,
                () -> InputValidator.requireOneOf("Crypto", Set.of("Cash", "Card"), "Payment method"));

        assertEquals("user@example.com", InputValidator.validateOptionalEmail(" user@example.com "));
        assertNull(InputValidator.validateOptionalEmail("  "));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.validateOptionalEmail("not-an-email"));

        assertEquals("+63 917-123-4567", InputValidator.validateOptionalContactNumber(" +63 917-123-4567 "));
        assertNull(InputValidator.validateOptionalContactNumber(null));
        assertThrows(IllegalArgumentException.class, () -> InputValidator.validateOptionalContactNumber("123"));

        assertDoesNotThrow(() -> InputValidator.validateDateRange("2026-11-01", "2026-11-30"));
        assertThrows(IllegalArgumentException.class,
                () -> InputValidator.validateDateRange("2026-11-30", "2026-11-01"));
    }

    @Test
    void passwordUtilHashesAndVerifiesPasswords() {
        String hash1 = PasswordUtil.hashPassword("adminpasswd123");
        String hash2 = PasswordUtil.hashPassword("adminpasswd123");

        assertTrue(PasswordUtil.isHashed(hash1));
        assertNotEquals(hash1, hash2);
        assertTrue(PasswordUtil.verifyPassword("adminpasswd123", hash1));
        assertFalse(PasswordUtil.verifyPassword("wrong", hash1));

        // Seeded plaintext compatibility until upgraded
        assertFalse(PasswordUtil.isHashed("adminpasswd123"));
        assertTrue(PasswordUtil.verifyPassword("adminpasswd123", "adminpasswd123"));
        assertFalse(PasswordUtil.verifyPassword("wrong", "adminpasswd123"));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(" "));
    }
}
