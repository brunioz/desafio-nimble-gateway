package com.nimble.gateway.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CpfValidatorTest {

    @Test
    void validCpfDigits() {
        assertTrue(CpfValidator.isValid("52998224725"));
    }

    @Test
    void validCpfWithPunctuation() {
        assertTrue(CpfValidator.isValid("529.982.247-25"));
    }

    @Test
    void invalidCpfNull() {
        assertFalse(CpfValidator.isValid(null));
    }

    @Test
    void invalidCpfWrongLength() {
        assertFalse(CpfValidator.isValid("1234567890"));
        assertFalse(CpfValidator.isValid("123456789012"));
    }

    @Test
    void invalidCpfRepeatedDigits() {
        assertFalse(CpfValidator.isValid("00000000000"));
        assertFalse(CpfValidator.isValid("11111111111"));
    }
}