package com.cscodetech.freshfastfooddeliveryboy.utils;

/**
 * GPS helpers shared by live tracking and maps. Zero/null coords are treated as missing.
 */
public final class OrderCoords {

    private OrderCoords() {
    }

    public static boolean usable(Double lat, Double lng) {
        return lat != null && lng != null
                && Math.abs(lat) > 0.000001
                && Math.abs(lng) > 0.000001;
    }

    public static boolean isLiveStatus(String rawStatus) {
        String key = OrderStatusLocalizer.statusKey(rawStatus);
        return "asignado".equals(key) || "processing".equals(key);
    }

    public static boolean canTrack(String rawStatus) {
        String key = OrderStatusLocalizer.statusKey(rawStatus);
        return "pending".equals(key) || "asignado".equals(key) || "processing".equals(key);
    }
}
