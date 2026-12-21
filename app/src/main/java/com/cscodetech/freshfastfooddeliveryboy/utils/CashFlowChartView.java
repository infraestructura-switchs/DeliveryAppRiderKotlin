package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.cscodetech.freshfastfooddeliveryboy.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Wisecrypto-inspired cash-flow histogram: green bars go up, amber/red go down,
 * with a soft running-balance line.
 */
public class CashFlowChartView extends View {

    public static final class Point {
        public final double delta;
        public final double balance;
        public final String kind;

        public Point(double delta, double balance, String kind) {
            this.delta = delta;
            this.balance = balance;
            this.kind = kind == null ? "" : kind;
        }
    }

    private final List<Point> points = new ArrayList<>();
    private final Paint barUp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barDown = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barFloat = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint baseline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private final Path balancePath = new Path();
    private final Path fillPath = new Path();

    public CashFlowChartView(Context context) {
        super(context);
        init();
    }

    public CashFlowChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CashFlowChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        barUp.setStyle(Paint.Style.FILL);
        barUp.setColor(ContextCompat.getColor(getContext(), R.color.colorGreen));
        barDown.setStyle(Paint.Style.FILL);
        barDown.setColor(ContextCompat.getColor(getContext(), R.color.colorAmber));
        barFloat.setStyle(Paint.Style.FILL);
        barFloat.setColor(ContextCompat.getColor(getContext(), R.color.colorPrimary));
        baseline.setStyle(Paint.Style.STROKE);
        baseline.setStrokeWidth(dp(1f));
        baseline.setColor(ContextCompat.getColor(getContext(), R.color.colorDivider));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2.2f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setColor(ContextCompat.getColor(getContext(), R.color.colorPrimary));
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(0x336B2B8A);
        emptyPaint.setStyle(Paint.Style.FILL);
        emptyPaint.setColor(ContextCompat.getColor(getContext(), R.color.colorInputSoft));
        setMinimumHeight((int) dp(96f));
    }

    public void setPoints(List<Point> next) {
        points.clear();
        if (next != null) {
            points.addAll(next);
        }
        invalidate();
    }

    public void clearPoints() {
        points.clear();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth() - getPaddingLeft() - getPaddingRight();
        float h = getHeight() - getPaddingTop() - getPaddingBottom();
        float left = getPaddingLeft();
        float top = getPaddingTop();
        if (w <= 0 || h <= 0) {
            return;
        }

        float midY = top + h * 0.58f;
        canvas.drawLine(left, midY, left + w, midY, baseline);

        if (points.isEmpty()) {
            float emptyH = h * 0.22f;
            barRect.set(left + dp(8f), midY - emptyH, left + w - dp(8f), midY);
            canvas.drawRoundRect(barRect, dp(6f), dp(6f), emptyPaint);
            return;
        }

        double maxAbs = 0;
        double maxBal = 0;
        double minBal = 0;
        for (Point p : points) {
            maxAbs = Math.max(maxAbs, Math.abs(p.delta));
            maxBal = Math.max(maxBal, p.balance);
            minBal = Math.min(minBal, p.balance);
        }
        if (maxAbs <= 0) {
            maxAbs = 1;
        }
        double balSpan = Math.max(1, maxBal - Math.min(0, minBal));

        int n = points.size();
        float gap = dp(4f);
        float barW = Math.max(dp(6f), (w - gap * (n + 1)) / n);
        if (barW * n + gap * (n + 1) > w) {
            barW = (w - gap * (n + 1)) / n;
        }
        float maxBarH = h * 0.42f;

        balancePath.reset();
        fillPath.reset();
        boolean pathStarted = false;

        for (int i = 0; i < n; i++) {
            Point p = points.get(i);
            float x = left + gap + i * (barW + gap);
            float cx = x + barW / 2f;
            float barH = (float) (Math.abs(p.delta) / maxAbs * maxBarH);
            barH = Math.max(barH, dp(3f));

            Paint paint = barUp;
            if ("out".equals(p.kind) || p.delta < 0) {
                paint = barDown;
                barRect.set(x, midY, x + barW, midY + barH);
            } else if ("float".equals(p.kind)) {
                paint = barFloat;
                barRect.set(x, midY - barH, x + barW, midY);
            } else {
                barRect.set(x, midY - barH, x + barW, midY);
            }
            canvas.drawRoundRect(barRect, dp(4f), dp(4f), paint);

            float by = midY - (float) ((p.balance - Math.min(0, minBal)) / balSpan * (h * 0.48f));
            by = Math.max(top + dp(4f), Math.min(top + h - dp(4f), by));
            if (!pathStarted) {
                balancePath.moveTo(cx, by);
                fillPath.moveTo(cx, midY);
                fillPath.lineTo(cx, by);
                pathStarted = true;
            } else {
                balancePath.lineTo(cx, by);
                fillPath.lineTo(cx, by);
            }
        }

        if (pathStarted) {
            float lastX = left + gap + (n - 1) * (barW + gap) + barW / 2f;
            fillPath.lineTo(lastX, midY);
            fillPath.close();
            canvas.drawPath(fillPath, fillPaint);
            canvas.drawPath(balancePath, linePaint);
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
