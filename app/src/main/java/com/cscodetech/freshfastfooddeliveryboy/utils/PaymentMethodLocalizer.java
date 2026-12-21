package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem;

/**
 * Maps API payment-method labels to display names (Efectivo / Transferencia / …).
 * Does not use “Contra entrega” — that is payment timing, not method.
 */
public final class PaymentMethodLocalizer {

    private PaymentMethodLocalizer() {
    }

    public static String localize(Context context, String rawMethod) {
        if (context == null || rawMethod == null || rawMethod.trim().isEmpty()) {
            return rawMethod == null ? "" : rawMethod;
        }
        String key = rawMethod.trim().toLowerCase();
        if (key.matches("^\\d+$")) {
            return context.getString(R.string.label_payment_method_unknown, rawMethod.trim());
        }
        // Cash / efectivo (and legacy COD labels → show as cash method)
        if (key.equals("cod")
                || key.equals("cash")
                || key.equals("efectivo")
                || key.equals("cash on delivery")
                || key.contains("contra entrega")
                || key.contains("efectivo")
                || key.contains("cash on")) {
            return context.getString(R.string.label_payment_cash);
        }
        if (key.contains("card") || key.contains("tarjeta") || key.contains("credit") || key.contains("debit")) {
            return context.getString(R.string.label_payment_card);
        }
        if (key.contains("transfer") || key.contains("transferencia")) {
            return context.getString(R.string.label_payment_transfer);
        }
        if (key.contains("online") || key.contains("upi") || key.contains("wallet")) {
            return context.getString(R.string.label_payment_online);
        }
        if (key.contains("other") || key.contains("otro")) {
            return context.getString(R.string.label_payment_other);
        }
        return rawMethod.trim();
    }

    public static boolean isCash(String rawMethod) {
        if (rawMethod == null || rawMethod.trim().isEmpty()) {
            return false;
        }
        String key = rawMethod.trim().toLowerCase();
        return key.equals("cod")
                || key.equals("cash")
                || key.equals("efectivo")
                || key.contains("efectivo")
                || key.contains("cash");
    }

    /** Prefer method actually collected at delivery; else expected order method. */
    public static String displayForOrder(Context context, PendingOrderItem order) {
        if (order == null) {
            return "";
        }
        String collected = order.getCollectedPMethod();
        if (collected != null && !collected.trim().isEmpty()) {
            return localize(context, collected);
        }
        return localize(context, order.getPMethod());
    }
}
