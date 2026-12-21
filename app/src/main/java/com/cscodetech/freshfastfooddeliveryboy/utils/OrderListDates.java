package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Day keys for rider order lists: prefer {@code ddate}, else {@code odate}. */
public final class OrderListDates {

    public static final String KEY_PATTERN = "yyyy-MM-dd";

    private OrderListDates() {
    }

    public static String todayKey() {
        return dayKey(Calendar.getInstance());
    }

    public static String dayKey(Calendar calendar) {
        return formatter(KEY_PATTERN).format(startOfDay(calendar).getTime());
    }

    public static Calendar startOfDay(Calendar src) {
        Calendar c = (Calendar) src.clone();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    public static String parseToKey(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        if (value.isEmpty() || "--".equals(value)) {
            return "";
        }
        if (value.length() >= 10 && value.charAt(4) == '-') {
            Date parsed = tryParse(value.substring(0, 10), KEY_PATTERN);
            if (parsed != null) {
                Calendar c = Calendar.getInstance();
                c.setTime(parsed);
                return dayKey(c);
            }
        }
        Date dmy = tryParse(value.length() >= 10 ? value.substring(0, 10) : value, "dd-MM-yyyy");
        if (dmy != null) {
            Calendar c = Calendar.getInstance();
            c.setTime(dmy);
            return dayKey(c);
        }
        return "";
    }

    public static String listDayKey(PendingOrderItem order) {
        if (order == null) {
            return "";
        }
        String delivery = parseToKey(order.getDdate());
        if (!delivery.isEmpty()) {
            return delivery;
        }
        return parseToKey(order.getOdate());
    }

    public static Calendar parseKey(String key) {
        Date parsed = tryParse(key, KEY_PATTERN);
        Calendar c = Calendar.getInstance();
        if (parsed != null) {
            c.setTime(parsed);
        }
        return startOfDay(c);
    }

    public static String shiftKey(String key, int deltaDays) {
        Calendar c = parseKey(key == null || key.isEmpty() ? todayKey() : key);
        c.add(Calendar.DATE, deltaDays);
        return dayKey(c);
    }

    public static boolean isToday(String key) {
        return todayKey().equals(key);
    }

    public static List<PendingOrderItem> filter(List<PendingOrderItem> all, String dayKeyOrNull, String statusKeyOrNull) {
        List<PendingOrderItem> out = new ArrayList<>();
        if (all == null) {
            return out;
        }
        for (PendingOrderItem order : all) {
            if (dayKeyOrNull != null && !dayKeyOrNull.equals(listDayKey(order))) {
                continue;
            }
            if (statusKeyOrNull != null
                    && !statusKeyOrNull.equals(OrderStatusLocalizer.statusKey(order.getStatusRaw()))) {
                continue;
            }
            out.add(order);
        }
        return out;
    }

    public static Map<String, List<PendingOrderItem>> groupByDay(List<PendingOrderItem> orders) {
        LinkedHashMap<String, List<PendingOrderItem>> grouped = new LinkedHashMap<>();
        if (orders == null) {
            return grouped;
        }
        for (PendingOrderItem order : orders) {
            String key = listDayKey(order);
            List<PendingOrderItem> bucket = grouped.get(key);
            if (bucket == null) {
                bucket = new ArrayList<>();
                grouped.put(key, bucket);
            }
            bucket.add(order);
        }
        List<String> keys = new ArrayList<>(grouped.keySet());
        Collections.sort(keys, Collections.reverseOrder());
        LinkedHashMap<String, List<PendingOrderItem>> sorted = new LinkedHashMap<>();
        List<PendingOrderItem> unknown = grouped.get("");
        for (String key : keys) {
            if (key == null || key.isEmpty()) {
                continue;
            }
            sorted.put(key, grouped.get(key));
        }
        if (unknown != null) {
            sorted.put("", unknown);
        }
        return sorted;
    }

    public static List<OrderListRow> rows(List<PendingOrderItem> all, String dayKeyOrNull, String statusKeyOrNull) {
        List<OrderListRow> rows = new ArrayList<>();
        Map<String, List<PendingOrderItem>> grouped = groupByDay(filter(all, dayKeyOrNull, statusKeyOrNull));
        for (Map.Entry<String, List<PendingOrderItem>> entry : grouped.entrySet()) {
            rows.add(OrderListRow.header(entry.getKey()));
            for (PendingOrderItem order : entry.getValue()) {
                rows.add(OrderListRow.order(order));
            }
        }
        return rows;
    }

    public static String headerLabel(Context context, String dayKey) {
        if (context == null) {
            return dayKey == null ? "" : dayKey;
        }
        if (dayKey == null || dayKey.isEmpty()) {
            return context.getString(R.string.orders_unknown_date);
        }
        if (isToday(dayKey)) {
            return context.getString(R.string.filter_date_today);
        }
        Calendar day = parseKey(dayKey);
        return DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(day.getTime());
    }

    private static SimpleDateFormat formatter(String pattern) {
        SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
        sdf.setLenient(false);
        return sdf;
    }

    private static Date tryParse(String raw, String pattern) {
        try {
            return formatter(pattern).parse(raw);
        } catch (ParseException e) {
            return null;
        }
    }
}
