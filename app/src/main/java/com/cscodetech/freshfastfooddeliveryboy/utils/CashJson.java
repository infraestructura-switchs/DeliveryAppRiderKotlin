package com.cscodetech.freshfastfooddeliveryboy.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Shared JSON helpers for cash register screens. */
public final class CashJson {

    private CashJson() {
    }

    public static String asString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return "";
        }
        try {
            return obj.get(key).getAsString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String firstNonEmpty(String... values) {
        if (values == null) {
            return "";
        }
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return "";
    }

    public static double parseMoney(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return 0;
        }
        try {
            return Double.parseDouble(raw.trim().replace(",", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    public static String formatPlain(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    public static String sumStrings(String a, String b) {
        return formatPlain(parseMoney(a) + parseMoney(b));
    }

    public static List<CashFlowChartView.Point> parseChartPoints(JsonObject chart) {
        List<CashFlowChartView.Point> out = new ArrayList<>();
        if (chart == null || !chart.has("points") || !chart.get("points").isJsonArray()) {
            return out;
        }
        JsonArray arr = chart.getAsJsonArray("points");
        for (JsonElement el : arr) {
            if (el == null || !el.isJsonObject()) {
                continue;
            }
            JsonObject row = el.getAsJsonObject();
            out.add(new CashFlowChartView.Point(
                    parseMoney(asString(row, "delta")),
                    parseMoney(asString(row, "balance")),
                    asString(row, "kind")));
        }
        return out;
    }

    public static ChartFallback buildChartFromMovements(JsonObject shift, JsonArray movements) {
        ChartFallback fb = new ChartFallback();
        double opening = parseMoney(asString(shift, "opening_float"));
        double running = opening;
        double inSum = Math.max(0, opening);
        double outSum = 0;
        if (opening != 0 || shift != null) {
            fb.points.add(new CashFlowChartView.Point(opening, running, "float"));
        }
        if (movements != null) {
            for (int i = 0; i < movements.size(); i++) {
                JsonObject row = movements.get(i).getAsJsonObject();
                String type = asString(row, "type");
                double amount = parseMoney(asString(row, "amount"));
                if (amount <= 0 || "opening_float".equals(type)) {
                    continue;
                }
                if ("cash_sale".equals(type) || "other_sale".equals(type) || "cash_in".equals(type)) {
                    running += amount;
                    inSum += amount;
                    fb.points.add(new CashFlowChartView.Point(amount, running, "in"));
                    if ("cash_sale".equals(type) && "delivered".equals(asString(row, "handover_status"))) {
                        running -= amount;
                        outSum += amount;
                        fb.points.add(new CashFlowChartView.Point(-amount, running, "out"));
                    }
                } else if ("cash_out".equals(type)) {
                    running -= amount;
                    outSum += amount;
                    fb.points.add(new CashFlowChartView.Point(-amount, running, "out"));
                }
            }
        }
        fb.totalIn = formatPlain(inSum);
        fb.totalOut = formatPlain(outSum);
        fb.balance = formatPlain(Math.max(0, running));
        return fb;
    }

    public static final class ChartFallback {
        public final List<CashFlowChartView.Point> points = new ArrayList<>();
        public String totalIn = "0.00";
        public String totalOut = "0.00";
        public String balance = "0.00";
    }
}
