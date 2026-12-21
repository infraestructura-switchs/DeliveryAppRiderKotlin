package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.os.LocaleList;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * Sets Spanish (Colombia, es-CO) as the default locale while preserving
 * English (en) when explicitly chosen via AppCompat per-app locales.
 */
public final class LocaleHelper {

    public static final Locale DEFAULT_LOCALE = new Locale("es", "CO");

    private LocaleHelper() {
    }

    /** Ensure default application locale is es-CO unless user explicitly configured another supported locale. */
    public static void followSystemLocales() {
        LocaleListCompat current = AppCompatDelegate.getApplicationLocales();
        if (current.isEmpty()) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("es-CO"));
        }
    }

    public static Context wrap(Context context) {
        if (context == null) {
            return null;
        }
        Locale target = deviceLocale();
        Locale.setDefault(target);

        Configuration config = new Configuration(context.getResources().getConfiguration());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(new LocaleList(target));
        } else {
            //noinspection deprecation
            config.setLocale(target);
        }
        return context.createConfigurationContext(config);
    }

    public static Locale deviceLocale() {
        LocaleListCompat appLocales = AppCompatDelegate.getApplicationLocales();
        if (!appLocales.isEmpty() && appLocales.get(0) != null) {
            return normalize(appLocales.get(0));
        }
        return DEFAULT_LOCALE;
    }

    public static Locale deviceLocale(Context context) {
        return deviceLocale();
    }

    /** Map to supported app languages: es-CO (default) or en. */
    private static Locale normalize(Locale locale) {
        if (locale == null) {
            return DEFAULT_LOCALE;
        }
        if ("en".equalsIgnoreCase(locale.getLanguage())) {
            return Locale.ENGLISH;
        }
        return DEFAULT_LOCALE;
    }

    public static boolean isSpanish(Context context) {
        return "es".equalsIgnoreCase(deviceLocale().getLanguage());
    }
}
