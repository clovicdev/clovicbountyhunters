package me.clovic.bountyhunter.util;

import java.text.DecimalFormat;

public final class NumberFormatUtil {
    private static final DecimalFormat MONEY_FORMAT = new DecimalFormat("#,##0.##");

    private NumberFormatUtil() {
    }

    public static String money(double amount) {
        synchronized (MONEY_FORMAT) {
            return MONEY_FORMAT.format(amount);
        }
    }

    public static String compact(double amount) {
        double absolute = Math.abs(amount);
        if (absolute >= 1_000_000_000) {
            return trim(amount / 1_000_000_000) + "B";
        }
        if (absolute >= 1_000_000) {
            return trim(amount / 1_000_000) + "M";
        }
        if (absolute >= 1_000) {
            return trim(amount / 1_000) + "K";
        }
        return money(amount);
    }

    private static String trim(double value) {
        String formatted = String.format("%.1f", value);
        return formatted.endsWith(".0") ? formatted.substring(0, formatted.length() - 2) : formatted;
    }
}
