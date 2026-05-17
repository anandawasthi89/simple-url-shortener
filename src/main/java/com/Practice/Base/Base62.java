package com.Practice.Base;

import java.math.BigInteger;

public class Base62 {
    // Standard GMP-style alphabet (0-9, A-Z, a-z)
    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(62);

    public static String encode(BigInteger number) {
        // Handle negative numbers or explicit business logic rules
        if (number == null || number.signum() < 0) {
            throw new IllegalArgumentException("Number must be non-negative and not null");
        }
        if (number.equals(BigInteger.ZERO)) {
            return "0";
        }

        StringBuilder sb = new StringBuilder();
        BigInteger current = number;

        while (current.signum() > 0) {
            // divideAndRemainder returns an array: [quotient, remainder]
            BigInteger[] quotientAndRemainder = current.divideAndRemainder(BASE);
            int remainder = quotientAndRemainder[1].intValue();

            sb.append(ALPHABET.charAt(remainder));
            current = quotientAndRemainder[0];
        }

        // Reverse because remainders are calculated from least to most significant digit
        return sb.reverse().toString();
    }

    public static BigInteger decode(String base62Str) {
        if (base62Str == null || base62Str.isEmpty()) {
            throw new IllegalArgumentException("String cannot be null or empty");
        }

        BigInteger result = BigInteger.ZERO;
        for (int i = 0; i < base62Str.length(); i++) {
            int charIndex = ALPHABET.indexOf(base62Str.charAt(i));
            if (charIndex == -1) {
                throw new IllegalArgumentException("Invalid Base62 character: " + base62Str.charAt(i));
            }

            // result = result * BASE + charIndex
            result = result.multiply(BASE).add(BigInteger.valueOf(charIndex));
        }
        return result;
    }
}
