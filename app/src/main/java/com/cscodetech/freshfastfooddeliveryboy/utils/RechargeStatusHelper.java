package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.cscodetech.freshfastfooddeliveryboy.R;

import java.util.Locale;

/**
 * Maps recharge API statuses to labels + soft chips (existing palette).
 * Activo / Pendiente → amber, Validado → green, Rechazado → red.
 */
public final class RechargeStatusHelper {

    public enum Kind {
        PENDING,
        VALIDATED,
        REJECTED,
        OTHER
    }

    private RechargeStatusHelper() {}

    @NonNull
    public static Kind kind(String status) {
        String s = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        if (s.contains("valid") || s.contains("aprob") || "ok".equals(s)) {
            return Kind.VALIDATED;
        }
        if (s.contains("rechaz") || s.contains("reject") || s.contains("cancel")) {
            return Kind.REJECTED;
        }
        // New uploads use "Activo"; treat as pending review.
        if (s.contains("pend") || s.contains("activ") || s.isEmpty()) {
            return Kind.PENDING;
        }
        return Kind.OTHER;
    }

    @NonNull
    public static String label(@NonNull Context context, String status) {
        switch (kind(status)) {
            case VALIDATED:
                return context.getString(R.string.recharge_status_validated);
            case REJECTED:
                return context.getString(R.string.recharge_status_rejected);
            case PENDING:
                return context.getString(R.string.recharge_status_pending);
            default:
                return status == null || status.trim().isEmpty()
                        ? context.getString(R.string.recharge_status_pending)
                        : status.trim();
        }
    }

    public static void bindChip(@NonNull Context context, @NonNull TextView chip, String status) {
        chip.setText(label(context, status));
        switch (kind(status)) {
            case VALIDATED:
                chip.setBackgroundResource(R.drawable.bg_chip_delivered);
                chip.setTextColor(ContextCompat.getColor(context, R.color.colorGreen));
                break;
            case REJECTED:
                chip.setBackgroundResource(R.drawable.bg_chip_rejected);
                chip.setTextColor(ContextCompat.getColor(context, R.color.colorred));
                break;
            case PENDING:
            default:
                chip.setBackgroundResource(R.drawable.bg_chip_pending);
                chip.setTextColor(ContextCompat.getColor(context, R.color.colorAmber));
                break;
        }
    }
}
