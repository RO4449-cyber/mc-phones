package com.isacc.phone;

import net.minecraft.util.RandomSource;

public final class Numbers {
    private static final String PREFIX = "689";

    public static String clean(String raw) {
        if (raw == null) {
            return "";
        } else {
            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < raw.length() && sb.length() < 10; i++) {
                char c = raw.charAt(i);
                if (c >= '0' && c <= '9') {
                    sb.append(c);
                }
            }

            return sb.toString();
        }
    }

    public static boolean valid(String digits) {
        return digits.length() >= 3 && digits.length() <= 10 && digits.equals(clean(digits));
    }

    public static String random(RandomSource random) {
        StringBuilder sb = new StringBuilder("0");
        sb.append("689".charAt(random.nextInt("689".length())));

        for (int i = 0; i < 8; i++) {
            sb.append((char)(48 + random.nextInt(10)));
        }

        return sb.toString();
    }

    public static String pretty(String digits) {
        int n = digits.length();
        if (n <= 4) {
            return digits;
        } else {
            return n <= 6
                ? digits.substring(0, 3) + "-" + digits.substring(3)
                : digits.substring(0, 3) + "-" + digits.substring(3, 6) + "-" + digits.substring(6);
        }
    }

    private Numbers() {
    }
}
