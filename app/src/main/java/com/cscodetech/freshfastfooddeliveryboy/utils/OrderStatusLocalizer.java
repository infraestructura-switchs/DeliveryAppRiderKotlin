package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;

import com.cscodetech.freshfastfooddeliveryboy.R;

import java.util.Locale;

/** Maps API order-status codes/labels to localized UI text. */
public final class OrderStatusLocalizer {

    private OrderStatusLocalizer() {
    }

    public static String statusKey(String rawStatus) {
        if (rawStatus == null || rawStatus.trim().isEmpty()) {
            return "pending";
        }
        String key = rawStatus.trim().toLowerCase(Locale.ROOT);
        if ("asignado".equals(key) || "assigned".equals(key)) {
            return "asignado";
        }
        if ("canceled".equals(key) || "cancelled".equals(key) || "cancel".equals(key)
                || "cancelado".equals(key)) {
            return "cancelled";
        }
        if ("complete".equals(key) || "completed".equals(key) || "delivered".equals(key)
                || "entregado".equals(key) || "completado".equals(key)) {
            return "completed";
        }
        if ("processing".equals(key) || "process".equals(key) || "en proceso".equals(key)
                || "on route".equals(key) || "on_route".equals(key)) {
            return "processing";
        }
        if ("pending".equals(key) || "pendiente".equals(key)) {
            return "pending";
        }
        return key;
    }

    public static int timelineStep(String rawStatus) {
        String key = statusKey(rawStatus);
        if ("cancelled".equals(key)) {
            return 0;
        }
        if ("asignado".equals(key)) {
            return 2;
        }
        if ("processing".equals(key)) {
            return 3;
        }
        if ("completed".equals(key)) {
            return 4;
        }
        return 1;
    }

    public static String[] stepLabels(Context context) {
        return new String[]{
                context.getString(R.string.status_step_pending),
                context.getString(R.string.status_step_assigned),
                context.getString(R.string.status_step_processing),
                context.getString(R.string.status_step_completed)
        };
    }

    public static String localize(Context context, String rawStatus) {
        if (context == null || rawStatus == null || rawStatus.trim().isEmpty()) {
            return rawStatus == null ? "" : rawStatus;
        }
        String key = rawStatus.trim().toLowerCase();
        switch (key) {
            case "pending":
            case "pendiente":
                return context.getString(R.string.status_pending);
            case "asignado":
            case "assigned":
                return context.getString(R.string.status_assigned);
            case "processing":
            case "en proceso":
            case "process":
                return context.getString(R.string.status_processing);
            case "confirmed":
            case "confirmado":
            case "confirmada":
                return context.getString(R.string.status_confirmed);
            case "delivered":
            case "deliverd":
            case "entregado":
            case "entregada":
                return context.getString(R.string.status_delivered);
            case "reject":
            case "rejected":
            case "rechazado":
            case "rechazada":
                return context.getString(R.string.status_rejected);
            case "cancel":
            case "cancelled":
            case "canceled":
            case "cancelado":
                return context.getString(R.string.status_cancelled);
            case "complete":
            case "completed":
            case "completado":
            case "completada":
                return context.getString(R.string.status_complete);
            default:
                return rawStatus;
        }
    }

    public static String eventTitle(Context context, String event, String from, String to) {
        return eventTitle(context, event, from, to, "", "");
    }

    public static String eventTitle(Context context, String event, String from, String to,
                                    String paymentFrom, String paymentTo) {
        String kind = event == null ? "" : event.trim().toLowerCase(Locale.ROOT);
        if ("payment".equals(kind)) {
            String payFrom = paymentFrom == null || paymentFrom.trim().isEmpty() ? from : paymentFrom;
            String payTo = paymentTo == null || paymentTo.trim().isEmpty() ? to : paymentTo;
            String fromLabel = payFrom == null || payFrom.trim().isEmpty() ? "" : PaymentStatusLocalizer.statusLabel(context, payFrom);
            String toLabel = payTo == null || payTo.trim().isEmpty() ? "" : PaymentStatusLocalizer.statusLabel(context, payTo);
            if (!fromLabel.isEmpty() && !toLabel.isEmpty()) {
                return context.getString(R.string.timeline_event_payment) + ": " + fromLabel + " → " + toLabel;
            }
            if (!toLabel.isEmpty()) {
                return context.getString(R.string.timeline_event_payment) + ": " + toLabel;
            }
            return eventName(context, event);
        }
        String fromLabel = from == null || from.trim().isEmpty() ? "" : localize(context, from);
        String toLabel = to == null || to.trim().isEmpty() ? "" : localize(context, to);
        if (!fromLabel.isEmpty() && !toLabel.isEmpty()) {
            return fromLabel + " → " + toLabel;
        }
        if (!toLabel.isEmpty()) {
            return toLabel;
        }
        return eventName(context, event);
    }

    public static String eventName(Context context, String event) {
        if (context == null || event == null) {
            return event == null ? "" : event;
        }
        switch (event.trim().toLowerCase(Locale.ROOT)) {
            case "created":
                return context.getString(R.string.timeline_event_created);
            case "assigned":
                return context.getString(R.string.timeline_event_assigned);
            case "unassigned":
                return context.getString(R.string.timeline_event_unassigned);
            case "status":
                return context.getString(R.string.timeline_event_status);
            case "cancelled":
            case "canceled":
                return context.getString(R.string.timeline_event_cancelled);
            case "completed":
                return context.getString(R.string.timeline_event_completed);
            case "payment":
                return context.getString(R.string.timeline_event_payment);
            case "rated":
                return context.getString(R.string.timeline_event_rated);
            case "updated":
                return context.getString(R.string.timeline_event_updated);
            default:
                return event;
        }
    }

    public static String actor(Context context, String type, String name) {
        if (context == null) {
            return name == null ? "" : name;
        }
        String key = type == null ? "system" : type.trim().toLowerCase(Locale.ROOT);
        int res;
        switch (key) {
            case "admin":
                res = R.string.timeline_actor_admin;
                break;
            case "rider":
                res = R.string.timeline_actor_rider;
                break;
            case "customer":
                res = R.string.timeline_actor_customer;
                break;
            default:
                res = R.string.timeline_actor_system;
                break;
        }
        String label = context.getString(res);
        if (name != null && !name.trim().isEmpty()) {
            return label + " · " + name.trim();
        }
        return label;
    }
}
