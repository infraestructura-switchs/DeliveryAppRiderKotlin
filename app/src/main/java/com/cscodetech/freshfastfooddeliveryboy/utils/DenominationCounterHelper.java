package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DenominationCounterHelper {

    public interface OnChangedListener {
        void onChanged();
    }

    public static final class Row {
        public final String id;
        public final double value;
        private int count;
        private final View root;
        private final TextView countView;
        private final TextView subtotalView;
        private final SessionManager sessionManager;

        Row(String id, double value, View root, TextView countView, TextView subtotalView, SessionManager sessionManager) {
            this.id = id;
            this.value = value;
            this.root = root;
            this.countView = countView;
            this.subtotalView = subtotalView;
            this.sessionManager = sessionManager;
            this.count = 0;
            updateView();
        }

        int getCount() {
            return count;
        }

        void setCount(int next) {
            count = Math.max(0, next);
            updateView();
        }

        void adjust(int delta) {
            setCount(count + delta);
        }

        private void updateView() {
            countView.setText(String.valueOf(count));
            if (root != null) {
                root.setBackgroundResource(count > 0
                        ? R.drawable.bg_denom_card_active
                        : R.drawable.bg_denom_card_idle);
            }
            if (subtotalView != null) {
                if (count > 0) {
                    double subtotal = value * count;
                    subtotalView.setVisibility(View.VISIBLE);
                    subtotalView.setText(subtotalView.getContext().getString(
                            R.string.cash_denom_subtotal,
                            sessionManager.formatMoney(String.valueOf(subtotal))));
                } else {
                    subtotalView.setVisibility(View.GONE);
                }
            }
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private OnChangedListener listener;

    public void setOnChangedListener(OnChangedListener listener) {
        this.listener = listener;
    }

    public boolean hasRows() {
        return !rows.isEmpty();
    }

    public boolean hasPositiveCount() {
        for (Row row : rows) {
            if (row.getCount() > 0) {
                return true;
            }
        }
        return false;
    }

    public void clear(ViewGroup container) {
        rows.clear();
        if (container != null) {
            container.removeAllViews();
        }
        notifyChanged();
    }

    /** 2 columns under ~360dp width so denomination cards stay tappable. */
    public static int recommendedColumns(Context context) {
        if (context == null) {
            return 2;
        }
        float widthDp = context.getResources().getDisplayMetrics().widthPixels
                / context.getResources().getDisplayMetrics().density;
        return widthDp < 360f ? 2 : 3;
    }

    public void bind(Context context, ViewGroup container, JsonArray denominations, SessionManager sessionManager) {
        bind(context, container, denominations, sessionManager, recommendedColumns(context));
    }

    public void bind(Context context, ViewGroup container, JsonArray denominations, SessionManager sessionManager, int columns) {
        clear(container);
        if (context == null || container == null || denominations == null || denominations.size() == 0) {
            return;
        }

        int columnCount = Math.max(2, Math.min(3, columns));
        if (container instanceof GridLayout) {
            ((GridLayout) container).setColumnCount(columnCount);
            ((GridLayout) container).setAlignmentMode(GridLayout.ALIGN_BOUNDS);
            ((GridLayout) container).setUseDefaultMargins(false);
        }

        LayoutInflater inflater = LayoutInflater.from(context);
        int margin = (int) (4 * context.getResources().getDisplayMetrics().density);
        for (int i = 0; i < denominations.size(); i++) {
            JsonObject rowJson = denominations.get(i).getAsJsonObject();
            String id = asString(rowJson, "id");
            String name = asString(rowJson, "name");
            String valueRaw = asString(rowJson, "value");
            double value = parseDouble(valueRaw);

            View item = inflater.inflate(R.layout.item_cash_denomination, container, false);
            View root = item.findViewById(R.id.lay_denom_root);
            TextView typeView = item.findViewById(R.id.txt_denom_type);
            TextView nameView = item.findViewById(R.id.txt_denom_name);
            TextView valueView = item.findViewById(R.id.txt_denom_value);
            TextView countView = item.findViewById(R.id.txt_denom_count);
            TextView subtotalView = item.findViewById(R.id.txt_denom_subtotal);
            View minusBtn = item.findViewById(R.id.btn_denom_minus);
            View plusBtn = item.findViewById(R.id.btn_denom_plus);

            if (typeView != null) {
                typeView.setVisibility(View.GONE);
            }
            valueView.setText(sessionManager.formatMoney(valueRaw));

            // Keep UI compact: show custom name only when it adds info beyond the amount.
            boolean showName = !name.isEmpty() && !name.equals(stripMoneyNoise(valueRaw));
            if (showName) {
                nameView.setVisibility(View.VISIBLE);
                nameView.setText(name);
            } else {
                nameView.setVisibility(View.GONE);
            }

            Row row = new Row(id, value, root != null ? root : item, countView, subtotalView, sessionManager);
            View.OnClickListener plus = v -> {
                row.adjust(1);
                notifyChanged();
            };
            View.OnClickListener minus = v -> {
                row.adjust(-1);
                notifyChanged();
            };
            minusBtn.setOnClickListener(minus);
            plusBtn.setOnClickListener(plus);
            if (root != null) {
                root.setOnClickListener(plus);
            } else {
                item.setOnClickListener(plus);
            }

            if (container instanceof GridLayout) {
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
                lp.width = 0;
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
                lp.setMargins(margin, margin, margin, margin);
                item.setLayoutParams(lp);
            } else if (container instanceof LinearLayout) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = margin * 2;
                item.setLayoutParams(lp);
            }

            rows.add(row);
            container.addView(item);
        }
        notifyChanged();
    }

    private static String stripMoneyNoise(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.replaceAll("\\.00$", "").replaceAll(",00$", "");
        try {
            double v = Double.parseDouble(raw);
            if (Math.abs(v - Math.rint(v)) < 0.0001) {
                cleaned = String.valueOf((long) Math.rint(v));
            }
        } catch (Exception ignored) {
        }
        return cleaned;
    }

    public void resetCounts() {
        for (Row row : rows) {
            row.setCount(0);
        }
        notifyChanged();
    }

    public double getTotal() {
        double total = 0;
        for (Row row : rows) {
            total += row.value * row.getCount();
        }
        return total;
    }

    public JsonArray buildCountsPayload() {
        JsonArray counts = new JsonArray();
        for (Row row : rows) {
            if (row.getCount() <= 0) {
                continue;
            }
            JsonObject item = new JsonObject();
            item.addProperty("id", row.id);
            item.addProperty("count", row.getCount());
            counts.add(item);
        }
        return counts;
    }

    private void notifyChanged() {
        if (listener != null) {
            listener.onChanged();
        }
    }

    private static double parseDouble(String raw) {
        if (raw == null || raw.isEmpty()) {
            return 0;
        }
        try {
            return Double.parseDouble(raw);
        } catch (Exception e) {
            return 0;
        }
    }

    private static String asString(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return "";
        }
        try {
            return obj.get(key).getAsString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String formatTotal(double total) {
        return String.format(Locale.US, "%.2f", total);
    }
}
