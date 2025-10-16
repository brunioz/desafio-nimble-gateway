package com.nimble.gateway.util;

public final class CpfValidator {

    private CpfValidator() {}

    public static boolean isValid(String cpf) {
        if (cpf == null) return false;
        String digits = cpf.replaceAll("\\D", "");
        if (digits.length() != 11) return false;
        if (digits.chars().distinct().count() == 1) return false; // rejeita repetições tipo 00000000000

        int d1 = calcDigit(digits.substring(0, 9), 10);
        int d2 = calcDigit(digits.substring(0, 9) + d1, 11);
        return digits.equals(digits.substring(0, 9) + d1 + d2);
    }

    private static int calcDigit(String base, int weightStart) {
        int sum = 0;
        for (int i = 0; i < base.length(); i++) {
            int num = base.charAt(i) - '0';
            sum += num * (weightStart - i);
        }
        int mod = sum % 11;
        int digit = 11 - mod;
        return (digit >= 10) ? 0 : digit;
    }
}