package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;

import com.cscodetech.freshfastfooddeliveryboy.MyApplication;

/**
 * Safe string lookup for non-UI classes (uses Application context when needed).
 */
public final class AppStrings {

    private AppStrings() {
    }

    public static String get(int resId) {
        Context ctx = MyApplication.mContext;
        if (ctx == null) {
            return "";
        }
        return ctx.getString(resId);
    }

    public static String get(int resId, Object... args) {
        Context ctx = MyApplication.mContext;
        if (ctx == null) {
            return "";
        }
        return ctx.getString(resId, args);
    }

    public static String get(Context context, int resId) {
        if (context != null) {
            return context.getString(resId);
        }
        return get(resId);
    }

    public static String get(Context context, int resId, Object... args) {
        if (context != null) {
            return context.getString(resId, args);
        }
        return get(resId, args);
    }

    public static String orFallback(Context context, int resId, String fallback) {
        try {
            String value = get(context, resId);
            return value == null || value.isEmpty() ? fallback : value;
        } catch (Exception e) {
            return fallback;
        }
    }
}
