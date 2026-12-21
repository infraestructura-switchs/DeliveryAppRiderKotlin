package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;

/**
 * Modern BottomSheet replacements for legacy AlertDialog popups.
 */
public final class AppSheets {

    public interface ConfirmListener {
        void onConfirm();

        default void onCancel() {
        }
    }

    public interface OptionListener {
        void onOption(int index);
    }

    private AppSheets() {
    }

    public static void confirm(
            @NonNull Context context,
            @StringRes int titleRes,
            @StringRes int messageRes,
            @StringRes int confirmRes,
            @Nullable ConfirmListener listener) {
        confirm(context,
                context.getString(titleRes),
                context.getString(messageRes),
                context.getString(confirmRes),
                listener);
    }

    public static void confirm(
            @NonNull Context context,
            @NonNull CharSequence title,
            @NonNull CharSequence message,
            @NonNull CharSequence confirmLabel,
            @Nullable ConfirmListener listener) {
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        View root = LayoutInflater.from(context).inflate(R.layout.bottom_sheet_confirm, null, false);
        sheet.setContentView(root);
        expandSheet(sheet);

        TextView txtTitle = root.findViewById(R.id.txt_title);
        TextView txtMessage = root.findViewById(R.id.txt_message);
        TextView btnConfirm = root.findViewById(R.id.btn_confirm);
        TextView btnCancel = root.findViewById(R.id.btn_cancel);

        txtTitle.setText(title);
        txtMessage.setText(message);
        btnConfirm.setText(confirmLabel);

        final boolean[] confirmed = {false};
        btnConfirm.setOnClickListener(v -> {
            confirmed[0] = true;
            sheet.dismiss();
            if (listener != null) {
                listener.onConfirm();
            }
        });
        btnCancel.setOnClickListener(v -> sheet.dismiss());
        sheet.setOnDismissListener(dialog -> {
            if (!confirmed[0] && listener != null) {
                listener.onCancel();
            }
        });
        sheet.show();
    }

    public static void options(
            @NonNull Context context,
            @StringRes int titleRes,
            @NonNull CharSequence[] labels,
            @Nullable OptionListener listener) {
        options(context, context.getString(titleRes), labels, listener);
    }

    public static void options(
            @NonNull Context context,
            @NonNull CharSequence title,
            @NonNull CharSequence[] labels,
            @Nullable OptionListener listener) {
        BottomSheetDialog sheet = new BottomSheetDialog(context);
        View root = LayoutInflater.from(context).inflate(R.layout.bottom_sheet_options, null, false);
        sheet.setContentView(root);
        expandSheet(sheet);

        TextView txtTitle = root.findViewById(R.id.txt_title);
        LinearLayout layoutOptions = root.findViewById(R.id.layout_options);
        TextView btnCancel = root.findViewById(R.id.btn_cancel);

        txtTitle.setText(title);

        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView row = new TextView(context);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(context, 52));
            if (i > 0) {
                lp.topMargin = dp(context, 8);
            }
            row.setLayoutParams(lp);
            row.setBackgroundResource(R.drawable.bg_sheet_option_row);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(dp(context, 16), 0, dp(context, 16), 0);
            row.setText(labels[i]);
            row.setTextColor(context.getResources().getColor(R.color.colorBalck));
            row.setTextSize(15);
            row.setOnClickListener(v -> {
                sheet.dismiss();
                if (listener != null) {
                    listener.onOption(index);
                }
            });
            layoutOptions.addView(row);
        }

        btnCancel.setOnClickListener(v -> sheet.dismiss());
        sheet.show();
    }

    private static void expandSheet(@NonNull BottomSheetDialog sheet) {
        sheet.setOnShowListener(dialog -> {
            View bottom = sheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottom == null) {
                return;
            }
            com.google.android.material.bottomsheet.BottomSheetBehavior<View> behavior =
                    com.google.android.material.bottomsheet.BottomSheetBehavior.from(bottom);
            behavior.setSkipCollapsed(true);
            behavior.setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
            int max = Math.round(sheet.getContext().getResources().getDisplayMetrics().heightPixels * 0.9f);
            behavior.setMaxHeight(max);
        });
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
