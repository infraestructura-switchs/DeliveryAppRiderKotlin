package com.cscodetech.freshfastfooddeliveryboy.utils;

import com.cscodetech.freshfastfooddeliveryboy.model.CurrencyConfig;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class CurrencyFormat {

    private CurrencyFormat() {
    }

    public static String format(String amount, CurrencyConfig cfg) {
        return format(parseAmount(amount), cfg);
    }

    public static String format(double amount, CurrencyConfig cfg) {
        CurrencyConfig config = cfg != null ? cfg : new CurrencyConfig();
        int decimals = parseInt(config.getNoOfDecimal(), 2);
        if (decimals < 0) {
            decimals = 0;
        }
        if (decimals > 6) {
            decimals = 6;
        }
        String thousand = emptyTo(config.getThousandSeparator(), ",");
        String decimal = emptyTo(config.getDecimalSeparator(), ".");
        if (thousand.equals(decimal)) {
            thousand = ".".equals(decimal) ? "," : ".";
        }
        String symbol = config.getCurrencySymbol() == null ? "" : config.getCurrencySymbol();
        String position = config.getCurrencyPosition() == null ? "left" : config.getCurrencyPosition();

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(thousand.charAt(0));
        symbols.setDecimalSeparator(decimal.charAt(0));

        StringBuilder pattern = new StringBuilder("#,##0");
        if (decimals > 0) {
            pattern.append('.');
            for (int i = 0; i < decimals; i++) {
                pattern.append('0');
            }
        }
        DecimalFormat df = new DecimalFormat(pattern.toString(), symbols);
        df.setGroupingUsed(true);
        df.setMaximumFractionDigits(decimals);
        df.setMinimumFractionDigits(decimals);
        String number = df.format(amount);

        switch (position) {
            case "right":
                return number + symbol;
            case "left_with_space":
                return (symbol + " " + number).trim();
            case "right_with_space":
                return (number + " " + symbol).trim();
            default:
                return symbol + number;
        }
    }

    static double parseAmount(String amount) {
        if (amount == null) {
            return 0d;
        }
        String raw = amount.trim();
        if (raw.isEmpty()) {
            return 0d;
        }
        try {
            return Double.parseDouble(raw.replace(" ", "").replace(",", ""));
        } catch (Exception e) {
            return 0d;
        }
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static String emptyTo(String value, String fallback) {
        if (value == null || value.isEmpty()) {
            return fallback;
        }
        return value;
    }
}
