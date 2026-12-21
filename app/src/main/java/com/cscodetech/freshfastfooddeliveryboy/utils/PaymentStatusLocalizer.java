package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem;

/** Maps API payment_timing / payment_status to localized UI text. */
public final class PaymentStatusLocalizer {

    private PaymentStatusLocalizer() {
    }

    public static String statusKey(String status) {
        if (status == null || status.trim().isEmpty()) {
            return "pending";
        }
        String key = status.trim().toLowerCase();
        if ("paid".equals(key) || "pagado".equals(key)) {
            return "paid";
        }
        if ("failed".equals(key) || "fallido".equals(key)) {
            return "failed";
        }
        if ("refunded".equals(key) || "reembolsado".equals(key)) {
            return "refunded";
        }
        return "pending";
    }

    public static int timelineStep(String status) {
        String key = statusKey(status);
        if ("failed".equals(key)) {
            return 0;
        }
        if ("paid".equals(key) || "refunded".equals(key)) {
            return 2;
        }
        return 1;
    }

    public static String[] stepLabels(Context context) {
        return new String[]{
                context.getString(R.string.payment_step_pending),
                context.getString(R.string.payment_step_paid)
        };
    }

    public static String timingLabel(Context context, String timing) {
        if (context == null) {
            return timing == null ? "" : timing;
        }
        String key = timing == null ? "" : timing.trim().toLowerCase();
        if (key.equals("immediate") || key.equals("now") || key.equals("prepaid") || key.equals("pay_now")) {
            return context.getString(R.string.payment_timing_immediate);
        }
        return context.getString(R.string.payment_timing_on_delivery);
    }

    public static String statusLabel(Context context, String status) {
        if (context == null) {
            return status == null ? "" : status;
        }
        switch (statusKey(status)) {
            case "paid":
                return context.getString(R.string.payment_status_paid);
            case "failed":
                return context.getString(R.string.payment_status_failed);
            case "refunded":
                return context.getString(R.string.payment_status_refunded);
            case "pending":
            default:
                return context.getString(R.string.payment_status_pending);
        }
    }

    public static String chipLabel(Context context, PendingOrderItem order) {
        if (context == null || order == null) {
            return "";
        }
        String method = PaymentMethodLocalizer.displayForOrder(context, order);
        if (order.shouldCollectPayment()) {
            return context.getString(R.string.payment_collect_chip);
        }
        if ("paid".equalsIgnoreCase(order.getPaymentStatus())) {
            if (!method.isEmpty()) {
                return method;
            }
            return context.getString(R.string.payment_status_paid);
        }
        if (!method.isEmpty()) {
            return method;
        }
        return timingLabel(context, order.getPaymentTiming());
    }

    public static int tagBackgroundRes(String status) {
        switch (statusKey(status)) {
            case "paid":
                return R.drawable.bg_chip_delivered;
            case "failed":
                return R.drawable.bg_timeline_cancelled;
            case "refunded":
                return R.drawable.bg_chip_cod;
            case "pending":
            default:
                return R.drawable.bg_chip_pending;
        }
    }

    public static int tagForegroundRes(String status) {
        switch (statusKey(status)) {
            case "paid":
                return R.color.colorGreen;
            case "failed":
                return R.color.colorred;
            case "refunded":
                return R.color.colorperpul;
            case "pending":
            default:
                return R.color.colorAmber;
        }
    }

    public static void applyTag(TextView view, String status) {
        if (view == null) {
            return;
        }
        view.setBackgroundResource(tagBackgroundRes(status));
        view.setTextColor(ContextCompat.getColor(view.getContext(), tagForegroundRes(status)));
    }

    public static String collectBanner(Context context, PendingOrderItem order, String formattedAmount) {
        if (context == null || order == null || !order.shouldCollectPayment()) {
            return "";
        }
        String total = formattedAmount == null ? "" : formattedAmount;
        return context.getString(R.string.payment_collect_banner, total);
    }
}
