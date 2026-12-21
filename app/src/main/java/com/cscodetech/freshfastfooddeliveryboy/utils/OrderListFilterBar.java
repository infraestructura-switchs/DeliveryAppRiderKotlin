package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.app.DatePickerDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.cscodetech.freshfastfooddeliveryboy.R;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Date + status chips on the existing pending/delivered order pages. */
public final class OrderListFilterBar {

    public interface Listener {
        void onFilterChanged();
    }

    private final Context context;
    private final TextView txtDate;
    private final TextView txtToday;
    private final TextView txtAllDates;
    private final LinearLayout lvlStatusChips;
    private final View scrollStatus;
    private final Listener listener;
    private final List<TextView> statusChips = new ArrayList<>();

    private boolean allDates = true;
    private String selectedDayKey = OrderListDates.todayKey();
    private String selectedStatusKey;

    public OrderListFilterBar(View root, Context context, boolean showStatusChips, Listener listener) {
        this.context = context;
        this.listener = listener;
        txtDate = root.findViewById(R.id.txt_filter_date);
        txtToday = root.findViewById(R.id.txt_filter_today);
        txtAllDates = root.findViewById(R.id.txt_filter_all_dates);
        lvlStatusChips = root.findViewById(R.id.lvl_status_chips);
        scrollStatus = root.findViewById(R.id.scroll_status_chips);

        root.findViewById(R.id.txt_date_prev).setOnClickListener(v -> {
            allDates = false;
            selectedDayKey = OrderListDates.shiftKey(selectedDayKey, -1);
            refresh();
            listener.onFilterChanged();
        });
        root.findViewById(R.id.txt_date_next).setOnClickListener(v -> {
            allDates = false;
            selectedDayKey = OrderListDates.shiftKey(selectedDayKey, 1);
            refresh();
            listener.onFilterChanged();
        });
        txtDate.setOnClickListener(v -> showDatePicker());
        txtToday.setOnClickListener(v -> {
            allDates = false;
            selectedDayKey = OrderListDates.todayKey();
            refresh();
            listener.onFilterChanged();
        });
        txtAllDates.setOnClickListener(v -> {
            allDates = true;
            refresh();
            listener.onFilterChanged();
        });

        if (showStatusChips) {
            addStatusChip(context.getString(R.string.filter_status_all), null);
            addStatusChip(context.getString(R.string.status_pending), "pending");
            addStatusChip(context.getString(R.string.status_assigned), "asignado");
            addStatusChip(context.getString(R.string.status_processing), "processing");
        } else {
            scrollStatus.setVisibility(View.GONE);
        }
        refresh();
    }

    public String dayFilter() {
        return allDates ? null : selectedDayKey;
    }

    public String statusFilter() {
        return selectedStatusKey;
    }

    private void addStatusChip(String label, String statusKey) {
        TextView chip = (TextView) LayoutInflater.from(context)
                .inflate(R.layout.item_order_status_chip, lvlStatusChips, false);
        chip.setText(label);
        chip.setTag(statusKey);
        chip.setOnClickListener(v -> {
            selectedStatusKey = statusKey;
            refresh();
            listener.onFilterChanged();
        });
        lvlStatusChips.addView(chip);
        statusChips.add(chip);
    }

    private void refresh() {
        txtAllDates.setSelected(allDates);
        boolean todayOnly = !allDates && OrderListDates.isToday(selectedDayKey);
        txtToday.setSelected(todayOnly);
        styleChip(txtAllDates, allDates);
        styleChip(txtToday, todayOnly);
        if (allDates) {
            txtDate.setText(R.string.filter_dates_all);
        } else {
            Calendar day = OrderListDates.parseKey(selectedDayKey);
            String formatted = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault())
                    .format(day.getTime());
            if (OrderListDates.isToday(selectedDayKey)) {
                txtDate.setText(context.getString(R.string.filter_date_today) + " · " + formatted);
            } else {
                txtDate.setText(formatted);
            }
        }
        for (TextView chip : statusChips) {
            Object tag = chip.getTag();
            boolean selected = selectedStatusKey == null ? tag == null : selectedStatusKey.equals(tag);
            chip.setSelected(selected);
            styleChip(chip, selected);
        }
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setTextColor(ContextCompat.getColor(context,
                selected ? R.color.colorWhite : R.color.colorBalck));
    }

    private void showDatePicker() {
        Calendar selected = OrderListDates.parseKey(selectedDayKey);
        DatePickerDialog dialog = new DatePickerDialog(
                context,
                (picker, year, month, dayOfMonth) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, dayOfMonth);
                    selectedDayKey = OrderListDates.dayKey(picked);
                    allDates = false;
                    refresh();
                    listener.onFilterChanged();
                },
                selected.get(Calendar.YEAR),
                selected.get(Calendar.MONTH),
                selected.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }
}
