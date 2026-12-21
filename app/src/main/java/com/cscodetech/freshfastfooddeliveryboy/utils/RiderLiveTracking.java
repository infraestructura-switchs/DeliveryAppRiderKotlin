package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem;
import com.cscodetech.freshfastfooddeliveryboy.service.RiderLocationService;

import java.util.List;

/**
 * Starts or stops the GPS foreground service for in-route tracking and online presence heartbeat.
 */
public final class RiderLiveTracking {

    private RiderLiveTracking() {
    }

    public static boolean hasLocationPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static void requestPermissions(Activity activity, int requestCode) {
        if (activity == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 33) {
            activity.requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS
            }, requestCode);
        } else {
            activity.requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, requestCode);
        }
    }

    public static void start(Context context) {
        if (context == null || !hasLocationPermission(context)) {
            return;
        }
        try {
            Intent intent = new Intent(context, RiderLocationService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (RuntimeException ignored) {
            // Oppo/Android 14+ may reject FGS without notification permission; never crash Profile/Home.
        }
    }

    public static void stop(Context context) {
        if (context == null) {
            return;
        }
        try {
            context.stopService(new Intent(context, RiderLocationService.class));
        } catch (RuntimeException ignored) {
        }
    }

    /** Keep heartbeat while rider is available online (with or without open orders). */
    public static void syncAvailability(Context context, boolean online) {
        if (context == null) {
            return;
        }
        if (online) {
            start(context);
        } else {
            stop(context);
        }
    }

    public static void syncFromOrders(Context context, List<PendingOrderItem> orders) {
        if (context == null) {
            return;
        }
        boolean live = false;
        if (orders != null) {
            for (PendingOrderItem order : orders) {
                if (order != null && OrderCoords.isLiveStatus(order.getStatusRaw())) {
                    live = true;
                    break;
                }
            }
        }
        SessionManager sessionManager = new SessionManager(context);
        boolean online = sessionManager.getBooleanData("status");
        if (live || online) {
            start(context);
        } else {
            stop(context);
        }
    }
}
